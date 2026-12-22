import http from "node:http";
import net from "node:net";

const DEFAULT_PORTS = [8080, 8082];
const CACHE_TTL_MS = 2000;

function checkPort(host, port, timeoutMs = 300) {
  return new Promise((resolve) => {
    const socket = net.createConnection({ host, port });
    let settled = false;
    const finish = (ok) => {
      if (settled) return;
      settled = true;
      socket.destroy();
      resolve(ok);
    };
    socket.setTimeout(timeoutMs);
    socket.once("connect", () => finish(true));
    socket.once("timeout", () => finish(false));
    socket.once("error", () => finish(false));
  });
}

function parseExplicitTarget(rawUrl) {
  if (!rawUrl) return null;
  try {
    const u = new URL(rawUrl);
    return {
      host: u.hostname,
      port: Number(u.port || (u.protocol === "https:" ? 443 : 80)),
    };
  } catch {
    return null;
  }
}

export function createAutoApiProxyPlugin(options = {}) {
  const explicit = parseExplicitTarget(options.target || process.env.VITE_BACKEND_URL);
  const candidatePorts = options.ports || DEFAULT_PORTS;
  let cachedTarget = null;
  let cachedAt = 0;

  async function resolveTarget(force = false) {
    if (explicit) return explicit;
    if (!force && cachedTarget && Date.now() - cachedAt < CACHE_TTL_MS) {
      return cachedTarget;
    }
    for (const port of candidatePorts) {
      if (await checkPort("127.0.0.1", port)) {
        cachedTarget = { host: "127.0.0.1", port };
        cachedAt = Date.now();
        return cachedTarget;
      }
    }
    cachedTarget = null;
    cachedAt = 0;
    return null;
  }

  return {
    name: "ssi-auto-api-proxy",
    apply: "serve",
    configureServer(server) {
      server.middlewares.use("/api", async (req, res) => {
        const target = await resolveTarget(false);
        if (!target) {
          res.statusCode = 503;
          res.setHeader("Content-Type", "application/json");
          res.end(
            JSON.stringify({
              success: false,
              message: `Service temporarily unavailable. Start the backend on port ${candidatePorts.join(" or ")}.`,
            })
          );
          return;
        }

        const headers = { ...req.headers };
        headers.host = `${target.host}:${target.port}`;
        // Avoid CORS origin rejection when accessed via localhost:5173/5174 or LAN mobile IP.
        delete headers.origin;

        const proxyReq = http.request(
          {
            hostname: target.host,
            port: target.port,
            path: `/api${req.url || ""}`,
            method: req.method,
            headers,
          },
          (proxyRes) => {
            res.statusCode = proxyRes.statusCode || 502;
            for (const [key, value] of Object.entries(proxyRes.headers)) {
              if (value !== undefined) {
                res.setHeader(key, value);
              }
            }
            proxyRes.pipe(res);
          }
        );

        proxyReq.on("error", () => {
          cachedTarget = null;
          cachedAt = 0;
          if (!res.headersSent) {
            res.statusCode = 503;
            res.setHeader("Content-Type", "application/json");
            res.end(
              JSON.stringify({
                success: false,
                message: "Unable to connect right now. Please try again shortly.",
              })
            );
          } else {
            res.end();
          }
        });

        req.pipe(proxyReq);
      });
    },
  };
}

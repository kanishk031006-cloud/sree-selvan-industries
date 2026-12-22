import type { IncomingMessage, ServerResponse } from "node:http";

export interface AutoApiProxyOptions {
  target?: string;
  ports?: number[];
}

export interface AutoApiProxyPlugin {
  name: string;
  apply: "serve";
  configureServer: (server: {
    middlewares: {
      use: (
        route: string,
        fn: (req: IncomingMessage, res: ServerResponse) => void | Promise<void>
      ) => void;
    };
  }) => void;
}

export declare function createAutoApiProxyPlugin(
  options?: AutoApiProxyOptions
): AutoApiProxyPlugin;

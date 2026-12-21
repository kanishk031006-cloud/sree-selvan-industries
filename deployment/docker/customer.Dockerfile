FROM node:24-alpine AS build
WORKDIR /app

ARG VITE_API_BASE_URL=/api/v1
ARG VITE_WS_URL=/ws
ARG VITE_ADMIN_APP_URL=https://admin.sreeselvanindustries.com
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
ENV VITE_WS_URL=$VITE_WS_URL
ENV VITE_ADMIN_APP_URL=$VITE_ADMIN_APP_URL

COPY frontend/shared/ ./shared/
COPY frontend/customer/package*.json ./customer/
WORKDIR /app/customer
RUN npm ci || npm install
# Allow ../shared imports to resolve packages installed in /app/customer/node_modules
RUN ln -s /app/customer/node_modules /app/shared/node_modules
COPY frontend/customer/ ./
RUN npm run build

FROM nginx:1.27-alpine
COPY deployment/nginx/customer.nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/customer/dist /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]

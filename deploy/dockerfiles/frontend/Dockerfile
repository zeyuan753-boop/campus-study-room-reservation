# Multi-stage build for CSRS Vue3 Frontend
FROM docker.m.daocloud.io/library/node:20-alpine AS builder
WORKDIR /build
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --registry=https://registry.npmmirror.com
COPY frontend/ .
RUN npm run build

FROM docker.m.daocloud.io/library/nginx:1.25-alpine
COPY --from=builder /build/dist /usr/share/nginx/html
COPY deploy/dockerfiles/frontend/nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]

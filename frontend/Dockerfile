
# Stage 1: Build the Vite frontend
FROM node:22-alpine AS build

WORKDIR /app

COPY package*.json ./

RUN npm ci

COPY . .

ARG VITE_AI_API_BASE_URL=/ai
ENV VITE_AI_API_BASE_URL=$VITE_AI_API_BASE_URL

RUN npm run build

# Stage 2: Serve frontend using Nginx
FROM nginx:alpine

COPY --from=build /app/dist /usr/share/nginx/html

# Use our custom Nginx configuration
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]

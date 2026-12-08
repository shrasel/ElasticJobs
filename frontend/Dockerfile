FROM nginx:1.31-alpine

# Remove default nginx static assets
RUN rm -rf /usr/share/nginx/html/*

# Copy static frontend assets
COPY index.html /usr/share/nginx/html/
COPY styles.css /usr/share/nginx/html/
COPY app.js /usr/share/nginx/html/

# The official nginx image renders templates with runtime environment variables.
# Vercel supplies PORT to container services, while 8080 remains the local default.
COPY nginx.conf /etc/nginx/templates/default.conf.template

# Health check
HEALTHCHECK --interval=30s --timeout=3s --retries=3 \
  CMD wget -q -O - http://localhost/ || exit 1

ENV PORT=8080

EXPOSE 8080

CMD ["nginx", "-g", "daemon off;"]

# Interface CSR : des fichiers statiques, donc nginx suffit (ni Java ni Maven)
FROM nginx:alpine
COPY docker/csr/nginx.conf /etc/nginx/conf.d/default.conf
COPY src/main/resources/static/csr/ /usr/share/nginx/html/
COPY src/main/resources/static/css/ /usr/share/nginx/html/css/
EXPOSE 8081

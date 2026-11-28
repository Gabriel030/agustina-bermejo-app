FROM alpine:3.20
RUN apk add --no-cache curl bash
RUN addgroup -g 10001 ddns && adduser -D -H -u 10001 -G ddns ddns
COPY update.sh /usr/local/bin/update.sh
RUN chmod 0755 /usr/local/bin/update.sh
USER 10001:10001
ENTRYPOINT ["/usr/local/bin/update.sh"]

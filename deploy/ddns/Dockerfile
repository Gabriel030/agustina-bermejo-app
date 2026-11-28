FROM alpine:3.20
RUN apk add --no-cache curl bash
COPY update.sh /usr/local/bin/update.sh
RUN chmod 0755 /usr/local/bin/update.sh && adduser -D -H ddns
USER ddns
ENTRYPOINT ["/usr/local/bin/update.sh"]

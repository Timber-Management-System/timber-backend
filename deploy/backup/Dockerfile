# FR-58 backup container: pg_dump / pg_restore from the same PostgreSQL 16 version, plus curl, jq and age.
# The loop it runs is in deploy/compose.prod.yml (service "backup").
FROM postgres:16-alpine
RUN apk add --no-cache curl jq age tzdata
ENV TZ=Asia/Colombo
USER postgres

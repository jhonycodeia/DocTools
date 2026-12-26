FROM golang:1.26-alpine AS builder

WORKDIR /app
COPY ./src/main.go .
RUN CGO_ENABLED=0 GOOS=linux go build -o app ./main.go

FROM alpine:3.23

WORKDIR /app
COPY --from=builder /app/app .
CMD ["./app"]

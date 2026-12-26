# Probes de contenedores

[Inicio](../README.md) · [Pods](../pods/README.md) · [Service](../service/README.md)

Son campos de `spec.containers[]`. El kubelet los ejecuta en cada nodo.

| Probe | Pregunta | Cuando falla repetidamente |
| --- | --- | --- |
| `startupProbe` | ¿Terminó de arrancar el contenedor? | Reinicia el contenedor según su política. Mientras no tenga éxito, liveness y readiness esperan |
| `livenessProbe` | ¿Debe reiniciarse el contenedor por estar atascado? | El kubelet termina y vuelve a iniciar según la política |
| `readinessProbe` | ¿Está listo para recibir tráfico? | El contenedor sigue ejecutándose y el endpoint deja de estar listo para tráfico normal |

| Handler | Resultado positivo |
| --- | --- |
| `httpGet` | HTTP entre 200 y 399. Acepta `path`, `port`, `scheme` y `httpHeaders` |
| `tcpSocket` | Acepta la conexión TCP |
| `exec` | El comando sale con código 0. Para operadores de shell usa `sh -c` |
| `grpc` | gRPC Health responde `SERVING`. Usa puerto numérico y `service` opcional |

`initialDelaySeconds` espera antes de sondear, `periodSeconds` fija la frecuencia, `timeoutSeconds` el tiempo por intento, `failureThreshold` los fallos consecutivos y `successThreshold` los éxitos requeridos. Startup y liveness exigen `successThreshold: 1`. Los valores predeterminados de período, timeout y umbral de fallo son 10, 1 y 3 respectivamente. Una liveness que depende de un servicio remoto puede crear reinicios durante una interrupción de red. Diseña el endpoint de readiness para reflejar si realmente puede atender solicitudes.

## Práctica

```powershell
kubectl apply -f probes/ejemplos/liveness-exec.yaml -f probes/ejemplos/liveness-http.yaml -f probes/ejemplos/liveness-tcp.yaml -f probes/ejemplos/tres-sondas.yaml
kubectl get pods liveness-exec liveness-http goproxy web-sondas -w
kubectl describe pod/liveness-exec
kubectl get pod/web-sondas -o yaml
kubectl events --for=pod/liveness-exec --types=Warning
kubectl logs pod/liveness-http --previous
kubectl port-forward pod/web-sondas 8080:80
```

El archivo Exec borra su marca de salud tras unos 30 segundos. El demo HTTP cambia de respuesta a los pocos segundos y el comando con `--previous` tiene datos después del primer reinicio. El ejemplo TCP prueba conexión al puerto 8080. En el ejemplo de tres sondas, `curl.exe http://127.0.0.1:8080/` debería responder 200. Una salida de `describe` del demo Exec puede incluir `Warning Unhealthy ... Liveness probe failed` seguido de `Killing`.

```powershell
kubectl explain pod.spec.containers.startupProbe
kubectl explain pod.spec.containers.readinessProbe
kubectl delete -f probes/ejemplos/liveness-exec.yaml -f probes/ejemplos/liveness-http.yaml -f probes/ejemplos/liveness-tcp.yaml -f probes/ejemplos/tres-sondas.yaml
```

[Configurar sondas](https://kubernetes.io/docs/tasks/configure-pod-container/configure-liveness-readiness-startup-probes/) · [Detalle de los eventos](../detalles/operacion/README.md).

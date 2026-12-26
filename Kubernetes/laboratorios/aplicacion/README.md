# Laboratorio · frontend y backend

[Inicio](../../README.md) · [Laboratorios](../README.md) · [Service](../../service/README.md) · [DNS](../../namespaces/README.md)

El backend Go expone JSON con hora y hostname en el puerto 9090. Su Service interno escucha en el puerto 80. El frontend Nginx sirve HTML y reenvía `/api/` al backend mediante el DNS interno de Kubernetes. Desde el host, el navegador usa una sola dirección local y ambas respuestas vienen del mismo origen.

```text
Navegador → 127.0.0.1:8080 → Service frontend → Nginx
                                              └→ /api/ → Service backend:80 → Go:9090
```

1. Construye las imágenes en el perfil activo siguiendo el orden de las dependencias. Los manifiestos usan `imagePullPolicy: IfNotPresent`.
2. Aplica los manifiestos en un namespace nuevo para evitar colisiones con los otros ejercicios.

```powershell
minikube -p minikube image build -t k8s-hands-on:v2 laboratorios/aplicacion/backend
minikube -p minikube image build -t frontend-k8s-hands-on:v1 laboratorios/aplicacion/frontend
minikube -p minikube image ls
kubectl --context=minikube create namespace app-lab
kubectl --context=minikube -n app-lab apply -f laboratorios/aplicacion/backend/backend.yaml
kubectl --context=minikube -n app-lab rollout status deployment/backend-k8s-hands-on --timeout=120s
kubectl --context=minikube -n app-lab apply -f laboratorios/aplicacion/frontend/frontend.yml
kubectl --context=minikube -n app-lab rollout status deployment/frontend-k8s-hands-on --timeout=120s
kubectl --context=minikube -n app-lab get deploy,pod,svc
kubectl --context=minikube -n app-lab port-forward service/frontend-k8s-hands-on 8080:80
```

Abre `http://127.0.0.1:8080`. En otra terminal ejecuta `curl.exe http://127.0.0.1:8080/api/` para ver JSON. Salida ilustrativa:

```json
{"time":"2026-12-26T16:15:00Z","hostname":"backend-k8s-hands-on-5fb9fc7689-zabcd"}
```

| Falla | Qué consultar |
| --- | --- |
| `ImagePullBackOff` | Confirma el tag y el perfil con `minikube -p minikube image ls`, luego revisa `describe pod` |
| `host not found in upstream` en Nginx | Verifica que backend y frontend estén en `app-lab` y que exista `svc/backend-k8s-hands-on` |
| `502` | Comprueba endpoint listo y el `targetPort: 9090` con `describe svc` y `get endpointslices` |
| El navegador no muestra la hora | Prueba primero `/api/` y revisa los logs con `kubectl -n app-lab logs deploy/frontend-k8s-hands-on` |

Para terminar, detén el port-forward y ejecuta `kubectl --context=minikube delete namespace app-lab`. El código y los manifiestos originales están organizados en [backend](backend/backend.yaml) y [frontend](frontend/frontend.yml). El proxy está en [nginx.conf](frontend/nginx.conf).

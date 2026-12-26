# Ingress · entrada HTTP y HTTPS

[Inicio](../README.md) · [Service](../service/README.md) · [Detalle de red](../detalles/red/README.md)

Un Ingress (`networking.k8s.io/v1`, namespaced) enlaza hosts y rutas HTTP con Services de su namespace. Un IngressClass (`networking.k8s.io/v1`, global) identifica al controlador. El controlador materializa las reglas en un proxy o balanceador. Los manifiestos antiguos del controlador ingress-nginx están [archivados](archivo/nginx-controller.yaml.txt). Kubernetes retiró ese controlador comunitario en marzo de 2026. La API Ingress sigue estable y se mantiene congelada. Para funcionalidades nuevas existe [Gateway API](https://gateway-api.sigs.k8s.io/).

| Campo | Uso |
| --- | --- |
| `spec.ingressClassName` | Clase que procesa este Ingress |
| `spec.rules[].host` | Cabecera HTTP `Host` requerida |
| `pathType: Exact` | Coincide con una ruta exacta |
| `pathType: Prefix` | Coincide por segmentos de ruta. `/api` coincide con `/api/v1` |
| `pathType: ImplementationSpecific` | El controlador decide la semántica |
| `backend.service.name` y `port.name/number` | Service y puerto del Service |
| `spec.tls[].secretName` | Secret TLS del mismo namespace. Los hosts deben coincidir con el certificado |

## Práctica local con Traefik

Con el contexto Minikube activo, instala Helm y un controlador. Este laboratorio usa la clase `traefik`. Si ya tienes un controlador, ajusta `ingressClassName` al nombre que muestre tu clúster.

```powershell
helm repo add traefik https://traefik.github.io/charts
helm repo update
helm upgrade --install traefik traefik/traefik -n traefik --create-namespace --set providers.kubernetesIngress.enabled=true --set ingressClass.enabled=true --set ingressClass.name=traefik --set ingressClass.isDefaultClass=false --wait --timeout 5m
kubectl get ingressclass
kubectl apply -f ingress/ejemplos/ingress-example.yaml -f ingress/ejemplos/app-ingress2.yaml
kubectl apply -f ingress/ejemplos/ingress-rules.yaml -f ingress/ejemplos/ingress-host.yaml
kubectl rollout status deployment/ingress-depl --timeout=120s
kubectl rollout status deployment/api-deplo --timeout=120s
kubectl get ingress -o wide
kubectl describe ingress/ingress-por-ruta
kubectl port-forward -n traefik svc/traefik 8080:80
```

En otra terminal, usa estas solicitudes. En Bash sustituye `curl.exe` por `curl`. Las URL usan localhost y `Host` permite simular DNS sin editar el archivo hosts.

```powershell
curl.exe -H 'Host: app1.kube.test' http://127.0.0.1:8080/
curl.exe -H 'Host: app2.kube.test' http://127.0.0.1:8080/
curl.exe -H 'Host: entrada1.kube.test' http://127.0.0.1:8080/app1/
curl.exe -H 'Host: entrada2.kube.test' http://127.0.0.1:8080/servicio2/
```

Salida ilustrativa:

```text
Frontend de la practica
API de la practica
Frontend de la practica
API de la practica
```

```powershell
kubectl get ingressclass traefik -o yaml
kubectl explain ingress.spec.rules.http.paths
kubectl get endpointslices -l kubernetes.io/service-name=app-v1
kubectl logs -n traefik deployment/traefik --tail=50
kubectl create ingress ejemplo --class=traefik --rule='app1.kube.test/*=app-v1:8080' --dry-run=client -o yaml
kubectl delete -f ingress/ejemplos/ingress-rules.yaml -f ingress/ejemplos/ingress-host.yaml -f ingress/ejemplos/ingress-example.yaml -f ingress/ejemplos/app-ingress2.yaml
```

Puedes usar `kubectl edit ingress/ingress-por-ruta` para cambiar reglas durante la práctica. Para TLS, `kubectl create secret tls lab-tls --cert=certificado.crt --key=privada.key` carga material que ya tengas, y `spec.tls` asocia cada host a ese Secret. Si aparece 404, revisa host, ruta y si el servidor posterior sirve esa ruta. Si aparece 502/503, inspecciona los EndpointSlices, readiness y puertos. `STATUS.ADDRESS` puede quedar vacío con acceso por port-forward. Si el laboratorio instaló un Traefik exclusivo, puedes retirarlo con `helm uninstall traefik -n traefik`.

[Ingress](https://kubernetes.io/docs/concepts/services-networking/ingress/) · [Migración a v1](https://kubernetes.io/docs/reference/using-api/deprecation-guide/#ingress-v122) · [Retiro de ingress-nginx](https://kubernetes.io/blog/2026/01/29/ingress-nginx-statement/) · [Instalación de Traefik con Helm](https://doc.traefik.io/traefik/getting-started/quick-start-with-kubernetes/).

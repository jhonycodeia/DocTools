# ConfigMap

[Inicio](../README.md) · [Variables de entorno](../env/README.md) · [Secret](../secret/README.md) · [Detalle](../detalles/configuracion/README.md)

Un ConfigMap (`v1`, namespaced) desacopla datos de configuración de la imagen del contenedor. `data` contiene texto y `binaryData` bytes en base64. El recurso admite hasta 1 MiB de datos y puede marcarse `immutable: true`. Un Pod normalmente consume un ConfigMap de su mismo namespace.

| Forma de consumo | Cuándo se lee |
| --- | --- |
| `env[].valueFrom.configMapKeyRef` | Al arrancar el contenedor; selecciona una clave |
| `envFrom[].configMapRef` | Al arrancar; importa claves como variables |
| `volumes[].configMap` | El kubelet materializa archivos y actualiza el montaje con demora |
| Montaje `subPath` | Monta un archivo individual. Los cambios de la fuente requieren recrear el Pod |

## Crear e inspeccionar

```powershell
kubectl create configmap cm-literal --from-literal=MODO=demo
kubectl create configmap cm-archivos --from-file=configmaps/ejemplos/example
kubectl create configmap cm-env-file --from-env-file=configmaps/ejemplos/example/vars.example
kubectl create configmap otro --from-file=web.conf=configmaps/ejemplos/example/nginx.conf --dry-run=client -o yaml
kubectl get cm
kubectl describe configmap cm-archivos
kubectl get cm/cm-env-file -o yaml
kubectl edit cm/cm-literal
kubectl delete cm/cm-literal cm/cm-archivos cm/cm-env-file
```

`--from-file=directorio` crea una clave por nombre de archivo. `--from-env-file` convierte líneas `CLAVE=VALOR` en entradas. `--from-literal` es repetible. Para actualizar una fuente existente a partir de archivo puedes usar `kubectl create configmap cm-env-file --from-env-file=configmaps/ejemplos/example/vars.example --dry-run=client -o yaml | kubectl apply -f -`.

## Nginx con volumen y variables

```powershell
kubectl apply -f configmaps/ejemplos/cm-nginx-vol.yaml -f configmaps/ejemplos/cm-nginx-env.yaml
kubectl rollout status deployment/nginx-config-vol --timeout=120s
kubectl rollout status deployment/nginx-config-env --timeout=120s
kubectl describe cm/nginx-config
kubectl exec deploy/nginx-config-env -- printenv DB_HOST DB_USER
kubectl exec deploy/nginx-config-env -- sh /opt/script.sh
kubectl port-forward deploy/nginx-config-env 9090:9090
```

Desde otra terminal, `curl.exe http://127.0.0.1:9090/test.html` devuelve el texto preparado por el script. Para renovar las variables tras editar `cm/vars`, usa `kubectl rollout restart deployment/nginx-config-env` y sigue `rollout status`. Si cambia un archivo montado, la aplicación debe volver a leerlo. Usa `nginx -t` para comprobar la configuración y un rollout para recrear cuando sea apropiado.

```powershell
kubectl delete -f configmaps/ejemplos/cm-nginx-vol.yaml -f configmaps/ejemplos/cm-nginx-env.yaml
```

[ConfigMaps](https://kubernetes.io/docs/concepts/configuration/configmap/) · [Configurar un Pod con ConfigMap](https://kubernetes.io/docs/tasks/configure-pod-container/configure-pod-configmap/).

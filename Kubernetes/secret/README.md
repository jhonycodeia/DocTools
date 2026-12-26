# Secret

[Inicio](../README.md) · [Variables](../env/README.md) · [Roles](../roles/README.md) · [Detalle](../detalles/configuracion/README.md)

Un Secret (`v1`, namespaced) distribuye credenciales u otros valores sensibles. Base64 representa bytes. La confidencialidad depende de RBAC, cifrado en reposo, transporte y cómo la aplicación maneje el dato. Quien puede crear Pods en un namespace puede, en general, referenciar los Secrets de ese namespace. Los valores de los ejemplos son ficticios.

| Forma | Qué recibe Kubernetes |
| --- | --- |
| `data` | Valores codificados en base64 |
| `stringData` | Texto que el API server combina con `data`. Si coinciden claves, prevalece `stringData`. Con server-side apply, la documentación advierte que puede dar problemas |
| `type: Opaque` | Secret genérico |
| `kubernetes.io/tls` | `tls.crt` y `tls.key` |
| `kubernetes.io/dockerconfigjson` | Credenciales de registro para `imagePullSecrets` |
| `immutable: true` | Bloquea actualizaciones de datos |

## Crear, inspeccionar y consumir

```powershell
kubectl create secret generic demo-archivo --from-file=token=secret/ejemplos/files/test.txt
kubectl create secret generic demo-literal --from-literal=usuario=demo
kubectl get secrets
kubectl describe secret/demo-archivo
kubectl apply -f secret/ejemplos/secret-data.yaml -f secret/ejemplos/secret-stringdata.yaml
kubectl apply -f secret/ejemplos/pod-vol-secret.yaml -f secret/ejemplos/pod-vol-and-envs.yaml
kubectl wait --for=condition=Ready pod/pod-secret-vol pod/pod-secret-env --timeout=120s
kubectl describe pod/pod-secret-env
kubectl exec pod/pod-secret-env -- sh -c 'test -n "$PASSWORDTEST" && test -s /opt/user.txt && echo credencial-disponible'
```

Pod con volumen lee archivos. Pod con `secretKeyRef` recibe la variable al iniciar. Para actualizar un valor usado como variable, recrea el Pod o reinicia el Deployment que lo administra. Los volúmenes normales se actualizan con demora, y una aplicación puede necesitar releer el archivo. `kubectl edit secret/NOMBRE` abre el contenido codificado, así que úsalo solo en una sesión privada.

En PowerShell, con `mysecret` de la práctica, puedes demostrar la codificación sobre su usuario ficticio:

```powershell
$usuarioB64 = kubectl get secret mysecret -o 'jsonpath={.data.username}'
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($usuarioB64))
```

En Bash, la operación equivalente es `kubectl get secret mysecret -o jsonpath='{.data.username}' | base64 --decode`. `kubectl get secret -o yaml/json` puede exponer valores codificados. Para certificados o registro, también están `kubectl create secret tls NOMBRE --cert=archivo.crt --key=archivo.key` y `kubectl create secret docker-registry NOMBRE --from-file=.dockerconfigjson=config.json`. Usa un archivo autorizado para credenciales de registro y evita pasarlas por argumentos en un entorno compartido.

```powershell
kubectl delete -f secret/ejemplos/pod-vol-secret.yaml -f secret/ejemplos/pod-vol-and-envs.yaml
kubectl delete -f secret/ejemplos/secret-data.yaml -f secret/ejemplos/secret-stringdata.yaml
kubectl delete secret/demo-archivo secret/demo-literal
```

[Secret](https://kubernetes.io/docs/concepts/configuration/secret/) · [Buenas prácticas](https://kubernetes.io/docs/concepts/security/secrets-good-practices/).

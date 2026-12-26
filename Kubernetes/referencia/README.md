# Revisión de las notas de partida

[Inicio](../README.md) · [Nota original en texto](../info.md) · [Pasos RBAC originales](../roles/archivo/pasos-originales.txt)

Se incorporaron las ideas y ejercicios de `info.md` al árbol principal. Esta tabla permite localizar el cambio al consultar un comando apuntado en las notas. La referencia de trabajo es Kubernetes 1.36, con kubectl 1.36.1 disponible en el entorno de edición.

| Apunte original | Forma actual o aclaración | Guía |
| --- | --- | --- |
| `sudo usermod -aG docker $user` | En Bash, `sudo usermod -aG docker "$USER"` seguido de una sesión nueva. Pertenece a la instalación Docker rootful de Linux | [Minikube](../minikube/README.md) |
| `minikube start --driver=docker` | Válido. Puedes fijar perfil, recursos y versión de Kubernetes | [Minikube](../minikube/README.md) |
| `--vm-driver=none` y `authorization-mode=RBAC` | Driver actual `--driver`. Con kubeadm usa el RBAC de la configuración habitual, o experimenta en un perfil aislado con `Node,RBAC` | [Minikube](../minikube/README.md) |
| `minikube services ingress-nginx --url` | `minikube service NOMBRE --url -n NAMESPACE`. El controlador antiguo quedó archivado y el laboratorio moderno usa Traefik | [Ingress](../ingress/README.md) |
| `kubectl run --generator=run-pod/v1 ...` | `kubectl run podtest --image=nginx:alpine`. Para shell, `kubectl exec -it pod/podtest -- sh` | [Pods](../pods/README.md) |
| `kubectl apply -f dep.yml --record` | `kubectl apply -f deployment/ejemplos/dep.yaml`. El historial muestra `kubernetes.io/change-cause` si lo anotas explícitamente | [Deployment](../deployment/README.md) |
| `--to--revision=3` | `--to-revision=3` si la revisión existe. Consulta primero `rollout history` | [Deployment](../deployment/README.md) |
| `kubectl get deployment deployment.apps $name ...` | Usa una sola forma, `kubectl get deployment/NOMBRE -o yaml`. Filtra con `Select-String` en PowerShell | [Deployment](../deployment/README.md) |
| `kubectl describe configmaps niinx-config` | `kubectl describe configmap nginx-config`. Ajusta la ruta de `--from-file` al directorio que contiene los archivos | [ConfigMap](../configmaps/README.md) |
| `kubectl create secret generic mysecret --from-file=./files/text.txt` | El archivo existente es `secret/ejemplos/files/test.txt`. Usa un nombre temporal para evitar colisiones con `secret-data.yaml` | [Secret](../secret/README.md) |
| Decodificar una cadena arbitraria con `base64 --decode` | Usa un valor base64 válido. Aquí se prueba con el nombre ficticio del demo | [Secret](../secret/README.md) |
| `kubectl create namespaces test-name` | Forma canónica documentada, `kubectl create namespace test-ns`. Reutiliza el mismo nombre para consultar y borrar | [Namespaces](../namespaces/README.md) |
| `--cluster=minukube` | Usa `--cluster=minikube` o el nombre que devuelva `kubectl config get-clusters` | [kubectl](../kubectl/README.md) |
| `cat .kube/config` | `kubectl config view --minify` para inspeccionar el contexto activo con redacción de credenciales | [kubectl](../kubectl/README.md) |
| `backend-k8-hands.ci.svc.cluster.local` | En el manifiesto, `backend-k8s-hands-on.ci.svc.cluster.local`, si el dominio del clúster es `cluster.local` | [Namespaces](../namespaces/README.md) |
| Comentarios sobre `kube-system` y `kube-public` | `kube-system` agrupa componentes del clúster. `kube-public` contiene información pública por convención | [Namespaces](../namespaces/README.md) |
| `Recicle` | `Recycle`, opción obsoleta con pocos backends. `Retain` y `Delete` tienen políticas de recuperación distintas | [Volúmenes](../volume/README.md) |
| `qoS` y `Best Effort` | `QoS` con clases `Guaranteed`, `Burstable` y `BestEffort` | [Límites](../limit/README.md) |
| `minikube ssh` y una IP fija de Pod | Consultar IP por `get pods -o wide` o utilizar `kubectl port-forward` | [Minikube](../minikube/README.md) |
| Firmar el certificado de Ricardo copiando la clave de la CA | En un lab, genera clave y CSR local y solicita un certificado con la API `CertificateSigningRequest`. Para producción usa el proveedor de identidad | [Certificados](../detalles/certificados/README.md) |
| Ingress y RBAC `v1beta1` | Usa `networking.k8s.io/v1` y `rbac.authorization.k8s.io/v1`. Ingress v1 requiere `pathType` y nueva forma de backend | [Ingress](../ingress/README.md) |

## Comprobaciones del repositorio

Los 56 manifiestos YAML se revisaron con los esquemas de Kubernetes 1.36.1 y, para `Registro`, con el esquema de su propia CRD. Las comprobaciones estáticas cubrieron 106 objetos, incluidos los selectores y Services de los ejemplos de Ingress. Las salidas de Minikube documentadas son ilustrativas. Los resultados que dependen del scheduler, de un controlador, de una descarga de imagen o de los plugins se observan al ejecutar el laboratorio con un clúster activo.

[Guía de APIs eliminadas](https://kubernetes.io/docs/reference/using-api/deprecation-guide/) · [Referencia de kubectl](https://kubernetes.io/docs/reference/generated/kubectl/kubectl-commands/) · [Referencia de Minikube](https://minikube.sigs.k8s.io/docs/commands/).

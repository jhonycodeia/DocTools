# Detalles de certificados

[Inicio](../../README.md) · [Grupos de API](../README.md) · [Roles y usuarios](../../roles/README.md)

| Kind | API 1.36 | Alcance y propósito |
| --- | --- | --- |
| CertificateSigningRequest | `certificates.k8s.io/v1` | Global. Solicita certificados a un firmante mediante CSR PKCS#10 |
| ClusterTrustBundle | `certificates.k8s.io/v1beta1` | Global. Distribuye anclas de confianza en PEM. Su disponibilidad requiere configuración en 1.36 |
| PodCertificateRequest | `certificates.k8s.io/v1beta1` | Namespace. El kubelet solicita credenciales de Pods con una proyección `podCertificate` |

La aprobación deja una condición en el recurso. El firmante emite el certificado según su política y escribe `status.certificate`. Una CSR aprobada puede quedar sin certificado si el firmante, los usos o los permisos son incorrectos. `kubernetes.io/kube-apiserver-client` está orientado a clientes del API server.

## Laboratorio de certificado de usuario en Bash

Usa un perfil aislado de Minikube con permisos de administración. Necesitas OpenSSL y Bash. La clave se mantiene en un directorio temporal. El RoleBinding de la práctica autoriza a `ricardo` y el autenticador lee ese nombre del CN del certificado.

```bash
kubectl --context=minikube apply -f roles/ejemplos/ricardo-pods.yaml
lab_csr_dir=$(mktemp -d)
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$lab_csr_dir/ricardo.key"
openssl req -new -key "$lab_csr_dir/ricardo.key" -out "$lab_csr_dir/ricardo.csr" -subj '/CN=ricardo'
lab_csr_b64=$(openssl base64 -A -in "$lab_csr_dir/ricardo.csr")
kubectl --context=minikube apply -f - <<EOF
apiVersion: certificates.k8s.io/v1
kind: CertificateSigningRequest
metadata:
  name: ricardo-lab
spec:
  signerName: kubernetes.io/kube-apiserver-client
  expirationSeconds: 3600
  request: $lab_csr_b64
  usages:
    - client auth
EOF
kubectl --context=minikube get csr ricardo-lab
kubectl --context=minikube describe csr ricardo-lab
kubectl --context=minikube certificate approve ricardo-lab
kubectl --context=minikube get csr ricardo-lab -w
```

Cuando la CSR muestre `Approved,Issued`, sal de la espera con `Ctrl+C` y configura un kubeconfig separado. `kubectl certificate deny NOMBRE` permite rechazar una solicitud.

```bash
kubectl --context=minikube get csr ricardo-lab -o jsonpath='{.status.certificate}' |
  openssl base64 -A -d -out "$lab_csr_dir/ricardo.crt"
lab_server=$(kubectl --context=minikube config view --minify -o jsonpath='{.clusters[0].cluster.server}')
kubectl --context=minikube config view --minify --flatten --raw -o jsonpath='{.clusters[0].cluster.certificate-authority-data}' |
  openssl base64 -A -d -out "$lab_csr_dir/ca.crt"
kubectl --kubeconfig="$lab_csr_dir/config" config set-cluster minikube --server="$lab_server" --certificate-authority="$lab_csr_dir/ca.crt"
kubectl --kubeconfig="$lab_csr_dir/config" config set-credentials ricardo --client-certificate="$lab_csr_dir/ricardo.crt" --client-key="$lab_csr_dir/ricardo.key"
kubectl --kubeconfig="$lab_csr_dir/config" config set-context ricardo --cluster=minikube --user=ricardo --namespace=default
kubectl --kubeconfig="$lab_csr_dir/config" --context=ricardo auth whoami
kubectl --kubeconfig="$lab_csr_dir/config" --context=ricardo auth can-i get pods
kubectl --kubeconfig="$lab_csr_dir/config" --context=ricardo auth can-i delete pods
kubectl --context=minikube delete csr ricardo-lab
kubectl --context=minikube delete -f roles/ejemplos/ricardo-pods.yaml
rm -f -- "$lab_csr_dir/ricardo.key" "$lab_csr_dir/ricardo.csr" "$lab_csr_dir/ricardo.crt" "$lab_csr_dir/ca.crt" "$lab_csr_dir/config"
rmdir -- "$lab_csr_dir"
```

Borrar la CSR elimina el registro de la solicitud. El certificado emitido sigue vigente hasta expirar. Quitar el binding elimina el permiso concedido en esta práctica.

## Certificados proyectados en Pods

```powershell
kubectl api-resources --api-group=certificates.k8s.io -o wide
kubectl get csr
kubectl get clustertrustbundles
kubectl get podcertificaterequests -A
kubectl explain pod.spec.volumes.projected.sources
```

En 1.36, las dos consultas beta pueden devolver que el recurso no está servido. `ClusterTrustBundle` requiere el gate `ClusterTrustBundle` y `--runtime-config=certificates.k8s.io/v1beta1/clustertrustbundles=true` en el API server. La proyección en Pods también requiere `ClusterTrustBundleProjection`. `PodCertificateRequest` requiere su gate y habilitar `certificates.k8s.io/v1beta1/podcertificaterequests` en el API server. La aplicación consume archivos proyectados y debe manejar rotación.

[Certificados y CSR en 1.36](https://v1-36.docs.kubernetes.io/docs/reference/access-authn-authz/certificate-signing-requests/) · [Volúmenes proyectados](https://v1-36.docs.kubernetes.io/docs/concepts/storage/projected-volumes/).

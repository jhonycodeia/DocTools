sudo usermod -aG docker $user

# example
sudo usermod -aG docker jsarria

install kubectl  y minikube 

minikube start --driver=docker
minikube start --driver=docker --extra-config=apiserver.authorization-mode=RBAC
minikube status
minikube stop
minikube start

# ingress

kubectl get ns
kubectl get pods -n ingress-nginx


# user login

kubectl get roles


# ingress


# objetos y jerarqui
- pods
- replicaset
- deployment

kubectl get pods
kubectl get pods -l app=front
kubectl get pod podtest
kubectl get pods -l app=front -o wide
# obtener informacion pod

kubectl get rs
kubectl get rs rs-test -o yaml
# obtener replicaset

kubectl get deployment --show-labels

kubectl rollout status deployment $name

kubectl describe deployments.apps $name

kubectl rollout history deployment $name
kubectl rollout history deployment $name --revision=3

kubectl rollout undo deployment $name --to--revision=3

# deployment
kubectl apply -f dep.yml --record

kubectl get svc
kubectl describe svc $name

kubectl get deployment deployment.apps $name -o yaml | grep -i Pull -C 12

# configMap

kubectl get cm
kubectl describe configmaps niinx-config
kubectl create configmap nginx-config --from-file=example


# roles 


# volumen
emptyDir -- ligado al pod si se elimina almacenar cache
hostPath -- ligado node no produccion
cloud -- se necesita id fisico
pv
pvc

retain -- no se elimina los pv sin claim ni los datos
Recicle -- no elimina pv pero elimina todos los datos
Delete -- elimina los pv sin claim

kubectl get pv
kubectl get pvc

kubectl edit pv test-pv


# Secret

kubectl create secret generic mysecret --from-file=./files/text.txt
kubectl get secrets
kubectl describe secrets my-secret

echo Mwwdad | base64 --decode

# probes
- diagnosticos liveness , readinees , startups  


# limite range

kubectl get limitrange mem-cpu-limit-range -n dev

kubectl describe limitrange mem-cpu-limit-range -n dev




# node

kubectl get nodes
kubectl describe node minikube

qoS : Guaranteed | Burstable | Best Effort

# namespace

kubectl create namespaces test-name
kubectl get namespaces

kubectl get pods -n test-ns

kubectl delete pods podtest4 -n test-ns

dns namespaces
service + namespaces + svc.cluster.local
example: backend-k8-hands.ci.svc.cluster.local

# contexto
kubectl config current-context

kubectl config view

create
kubectl config set-context ci-context --namespace=ci --cluster=minukube --user=minikube
kubectl config use-context ci-context



cat .kube/config



kubectl run --generator=run-pod/v1 podtest --image=nginx:alpine -- bash


kube-system # red publica
kube-public # configuracion 


# service

ClusterIP | NodePort | LoadBalancer
minikube services ingress-nginx --url -n ingress-nginx


kubectl run podtest --image=nginx:alpine
# crear pod

kubectl delete pod podtest
# eliminar pods

kubectl describe pod podtest
# detalles pod

kubectl api-resources
# recursos api

kubectl exec -ti podtest -- sh
# entrar a un pod

kubectl logs podtest
# ver los logs
kubectl logs podtest -c cont1
# ver los cuando hay mas de 1 contenedor en pod

kubectl label pods podtest app=aweson
# add label



# crear pod por manifesto
kubectl apply -f pod.yaml
kubectl delete -f pod.yaml


# tips para ver que se desplego
kubectl port-forward <pod-name> 7000:<pod-port>
kubectl port-forward podtest 8080:80

http://localhost:8080

minikube ssh
curl http://10.244.0.3:80
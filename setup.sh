#!/usr/bin/env bash
set -e

CLUSTER=banco-de-sangue
IMAGE=banco-de-sangue:1.0
NS=banco-de-sangue

echo ">> 1/5 Construindo a imagem Docker da aplicacao"
docker build -t $IMAGE ./api

echo ">> 2/5 Criando o cluster Kubernetes (kind)"
if kind get clusters | grep -qx $CLUSTER; then
  echo "Cluster $CLUSTER ja existe"
else
  kind create cluster --name $CLUSTER
fi

echo ">> 3/5 Carregando a imagem no cluster"
kind load docker-image $IMAGE --name $CLUSTER

echo ">> 4/5 Aplicando os manifestos"
kubectl apply -f k8s/

echo ">> 5/5 Aguardando os servicos ficarem prontos"
for d in mysql app prometheus grafana; do
  kubectl rollout status deployment/$d -n $NS --timeout=240s
done

echo ""
kubectl get pods,svc,deploy -n $NS
echo ""
echo "Pronto. Para acessar o Grafana: kubectl port-forward -n $NS svc/grafana 3000:3000"
echo "Login: admin / admin123"
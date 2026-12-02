#!/bin/bash
# Build the tool server, load it into the kind cluster and roll it out.
# Safe to run again: it reuses the cluster and restarts the pod on the new image.
#
# Usage: scripts/deploy-kind.sh [--skip-tests]
set -euo pipefail
cd "$(dirname "$0")/.."

CLUSTER=ops
IMAGE=tool-server:0.1.0

step() { printf '\n==> %s\n' "$*"; }

command -v brew >/dev/null || eval "$(/opt/homebrew/bin/brew shellenv)"

step "Docker engine (Colima)"
colima status >/dev/null 2>&1 || colima start --cpu 4 --memory 4 --disk 40 --vm-type vz

if [[ "${1:-}" != "--skip-tests" ]]; then
  step "Tests"
  ./mvnw -q -B verify
fi

step "Image $IMAGE"
docker build -q -f tool-server/Dockerfile -t "$IMAGE" .

step "kind cluster '$CLUSTER'"
if ! kind get clusters | grep -qx "$CLUSTER"; then
  kind create cluster --config k8s/kind-config.yaml
fi
kubectl config use-context "kind-$CLUSTER" >/dev/null

step "Load image into kind"
kind load docker-image "$IMAGE" --name "$CLUSTER"

step "Apply manifests"
existed=$(kubectl -n tools get deployment tool-server -o name 2>/dev/null || true)
kubectl apply -k k8s/tools
if [[ -n "$existed" ]]; then
  # The tag doesn't change between builds, so restart explicitly to pick up the new image.
  kubectl -n tools rollout restart deployment/tool-server >/dev/null
fi
kubectl -n tools rollout status deployment/tool-server --timeout=180s

step "Done"
kubectl -n tools get pods -o wide
cat <<'EOF'

Try it:
  kubectl -n tools port-forward svc/tool-server 8081:8081
  scripts/mcp-smoke.sh            # in another terminal
EOF

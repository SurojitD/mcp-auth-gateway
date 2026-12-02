#!/bin/bash
# Smoke test: raw JSON-RPC against the tool server over Streamable HTTP.
# Usage: scripts/mcp-smoke.sh [url]   (default http://localhost:8081/mcp)
URL=${1:-http://localhost:8081/mcp}
TMP=$(mktemp)
H=(-H 'Content-Type: application/json' -H 'Accept: application/json, text/event-stream' -H 'MCP-Protocol-Version: 2025-11-25')
body() { sed -n 's/^data://p' | tr -d '\r'; }   # responses may arrive as an SSE frame

echo "== initialize"
SID=$(curl -s -D - -o "$TMP" "${H[@]}" $URL -d '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"curl-smoke","version":"1"}}}' | awk -F': ' 'tolower($1)=="mcp-session-id"{print $2}' | tr -d '\r')
(cat "$TMP" | body; cat "$TMP" | grep -v '^data:\|^event:\|^id:\|^$' ) | python3 -I -c "import sys,json;d=json.loads(sys.stdin.readline());r=d['result'];print('protocol',r['protocolVersion'],'| server',r['serverInfo'],'| session id present:',bool(sys.argv[1]))" "$SID"
H+=(-H "Mcp-Session-Id: $SID")
curl -s -o /dev/null -w 'initialized notification -> HTTP %{http_code}\n' "${H[@]}" $URL -d '{"jsonrpc":"2.0","method":"notifications/initialized"}'

rpc() { curl -s "${H[@]}" $URL -d "$1" | { r=$(body); [ -n "$r" ] && echo "$r" || cat; }; }

echo "== tools/list"
rpc '{"jsonrpc":"2.0","id":2,"method":"tools/list"}' | python3 -I -c "
import sys,json
for t in json.load(sys.stdin)['result']['tools']:
    print(' ', t['name'], '| required:', t['inputSchema'].get('required'), '| readOnly:', t['annotations']['readOnlyHint'])"

call() { rpc "{\"jsonrpc\":\"2.0\",\"id\":3,\"method\":\"tools/call\",\"params\":{\"name\":\"$1\",\"arguments\":$2}}" | python3 -I -c "
import sys,json
r=json.load(sys.stdin)['result']
print('  isError:', r.get('isError', False))
print('  ', r['content'][0]['text'][:600])"; }

echo "== get_delay_attribution ORD-1042";  call get_delay_attribution '{"orderId":"ORD-1042"}'
echo "== get_order_history ORD-1042";      call get_order_history '{"orderId":"ORD-1042"}'
echo "== get_route_progress ORD-1042";     call get_route_progress '{"orderId":"ORD-1042"}'
echo "== get_driver_events DRV-019";       call get_driver_events '{"driverId":"DRV-019"}'
echo "== get_driver_events DRV-018 (injected note)"; call get_driver_events '{"driverId":"DRV-018"}'
echo "== bad input: ORD-*";                call get_order_history '{"orderId":"ORD-*"}'
echo "== unknown tool";                    rpc '{"jsonrpc":"2.0","id":9,"method":"tools/call","params":{"name":"reassign_driver","arguments":{}}}'
echo
rm -f "$TMP"

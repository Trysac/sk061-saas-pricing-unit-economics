#!/bin/sh
# Lite checks (R01, R02, R03, R06, R07) of a costs file. Usage: margin.sh <costs.yaml>
if [ "$#" -ne 1 ]; then
  echo "usage: margin.sh <costs.yaml>" >&2
  exit 2
fi
file=$1
if [ ! -r "$file" ]; then
  echo "margin.sh: cannot read the costs file" >&2
  exit 2
fi
awk -v file="$file" -f "$(dirname "$0")/margin.awk" "$file"

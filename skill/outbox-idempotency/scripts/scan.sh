#!/bin/sh
set -eu

if [ "$#" -lt 1 ]; then
    echo "usage: scan.sh <path>" >&2
    exit 2
fi

target="$1"
if [ ! -e "$target" ]; then
    echo "error: path not found: $target" >&2
    exit 2
fi

script_dir=$(dirname "$0")
awk_file="$script_dir/rules.awk"
found=0

for file in $(find "$target" -type f \( -name '*.kt' -o -name '*.java' -o -name '*.properties' -o -name '*.yml' -o -name '*.yaml' \) | sort); do
    out=$(awk -f "$awk_file" "$file")
    if [ -n "$out" ]; then
        printf '%s\n' "$out"
        found=1
    fi
done

if [ "$found" -ne 0 ]; then
    exit 1
fi
exit 0

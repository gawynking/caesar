#!/bin/bash
set -u
echo "Task start at: $(date '+%Y-%m-%d %H:%M:%S')"
flink sql-client.sh -f "@{{ sqlFile }}"
status=$?
echo "Task end at: $(date '+%Y-%m-%d %H:%M:%S')"
exit ${status}

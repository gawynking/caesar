const KEYS = Object.freeze({
  parallelism: 'parallelism.default',
  checkpointInterval: 'execution.checkpointing.interval',
  checkpointMode: 'execution.checkpointing.mode',
  checkpointTimeout: 'execution.checkpointing.timeout',
  checkpointMinPause: 'execution.checkpointing.min-pause',
  maxConcurrentCheckpoints: 'execution.checkpointing.max-concurrent-checkpoints',
  stateBackend: 'state.backend',
  checkpointDir: 'state.checkpoints.dir',
  savepointDir: 'state.savepoints.dir',
  restartStrategy: 'restart-strategy.type',
  restartAttempts: 'restart-strategy.fixed-delay.attempts',
  restartDelay: 'restart-strategy.fixed-delay.delay',
  executionTarget: 'execution.target',
  restAddress: 'rest.address',
  restPort: 'rest.port'
});

function valueFor(lines, key) {
  const escaped = key.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const line = lines.find(item => new RegExp(`^\\s*set\\s+${escaped}\\s*=`, 'i').test(item));
  return line ? line.slice(line.indexOf('=') + 1).replace(/;\s*$/, '').trim() : '';
}

function numberValue(value, unit) {
  if (!value) return null;
  const numeric = Number(String(value).replace(new RegExp(`${unit}$`, 'i'), ''));
  return Number.isFinite(numeric) ? numeric : null;
}

export function parseRealtimeConfig(script, clusters = []) {
  const lines = String(script || '').split('\n');
  const config = {
    parallelism: numberValue(valueFor(lines, KEYS.parallelism)),
    checkpointInterval: numberValue(valueFor(lines, KEYS.checkpointInterval), 's'),
    checkpointMode: valueFor(lines, KEYS.checkpointMode) || 'EXACTLY_ONCE',
    checkpointTimeout: numberValue(valueFor(lines, KEYS.checkpointTimeout), 's') || 600,
    checkpointMinPause: numberValue(valueFor(lines, KEYS.checkpointMinPause), 's') || 0,
    maxConcurrentCheckpoints: numberValue(valueFor(lines, KEYS.maxConcurrentCheckpoints)) || 1,
    stateBackend: valueFor(lines, KEYS.stateBackend) || 'hashmap',
    checkpointDir: valueFor(lines, KEYS.checkpointDir),
    savepointDir: valueFor(lines, KEYS.savepointDir),
    restartStrategy: valueFor(lines, KEYS.restartStrategy) || 'fixed-delay',
    restartAttempts: numberValue(valueFor(lines, KEYS.restartAttempts)) || 3,
    restartDelay: numberValue(valueFor(lines, KEYS.restartDelay), 's') || 10,
    executionTarget: valueFor(lines, KEYS.executionTarget),
    restAddress: valueFor(lines, KEYS.restAddress),
    restPort: numberValue(valueFor(lines, KEYS.restPort)),
    clusterId: ''
  };
  const cluster = clusters.find(item => item.target === config.executionTarget && item.address === config.restAddress && Number(item.port) === Number(config.restPort));
  if (cluster) config.clusterId = String(cluster.id);
  return config;
}

export function applyRealtimeConfig(script, config) {
  const values = {
    [KEYS.parallelism]: config.parallelism,
    [KEYS.checkpointInterval]: config.checkpointInterval == null ? null : `${config.checkpointInterval}s`,
    [KEYS.checkpointMode]: config.checkpointMode,
    [KEYS.checkpointTimeout]: config.checkpointTimeout == null ? null : `${config.checkpointTimeout}s`,
    [KEYS.checkpointMinPause]: config.checkpointMinPause == null ? null : `${config.checkpointMinPause}s`,
    [KEYS.maxConcurrentCheckpoints]: config.maxConcurrentCheckpoints,
    [KEYS.stateBackend]: config.stateBackend,
    [KEYS.checkpointDir]: config.checkpointDir,
    [KEYS.savepointDir]: config.savepointDir,
    [KEYS.restartStrategy]: config.restartStrategy,
    [KEYS.restartAttempts]: config.restartStrategy === 'fixed-delay' ? config.restartAttempts : null,
    [KEYS.restartDelay]: config.restartStrategy === 'fixed-delay' ? `${config.restartDelay}s` : null,
    [KEYS.executionTarget]: config.executionTarget,
    [KEYS.restAddress]: config.restAddress,
    [KEYS.restPort]: config.restPort
  };
  const lines = String(script || '').split('\n');
  Object.entries(values).forEach(([key, value]) => {
    const escaped = key.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
    const matcher = new RegExp(`^\\s*set\\s+${escaped}\\s*=`, 'i');
    const index = lines.findIndex(line => matcher.test(line));
    if (value == null || value === '') {
      if (index >= 0) lines.splice(index, 1);
      return;
    }
    const replacement = `set ${key} = ${value};`;
    if (index >= 0) lines[index] = replacement;
    else {
      const heading = lines.findIndex(line => line.trim() === '## 引擎参数');
      if (heading >= 0) lines.splice(heading + 1, 0, replacement);
    }
  });
  return lines.join('\n');
}

const ENGINE_KEYS = Object.freeze({
  parallelism: 'parallelism.default',
  checkpoint: 'execution.checkpointing.interval',
  restart: 'restart-strategy.type'
});

function readSetting(lines, key, fallback) {
  const line = lines.find(value => value.trim().startsWith(`set ${key} =`));
  return line ? line.split('=').slice(1).join('=').replace(';', '').trim() : fallback;
}

export function parseRealtimeConfig(script) {
  const lines = String(script || '').split('\n');
  const parallelismValue = readSetting(lines, ENGINE_KEYS.parallelism, '');
  const checkpointValue = readSetting(lines, ENGINE_KEYS.checkpoint, '');
  return {
    parallelism: parallelismValue ? Number(parallelismValue) : null,
    checkpointInterval: checkpointValue ? parseInt(checkpointValue, 10) || null : null,
    restartStrategy: readSetting(lines, ENGINE_KEYS.restart, '')
  };
}

export function applyRealtimeConfig(script, config) {
  const values = {
    [ENGINE_KEYS.parallelism]: config.parallelism,
    [ENGINE_KEYS.checkpoint]: config.checkpointInterval == null ? null : `${config.checkpointInterval}s`,
    [ENGINE_KEYS.restart]: config.restartStrategy
  };
  const lines = String(script || '').split('\n');
  Object.keys(values).forEach(key => {
    if (values[key] == null || values[key] === '') return;
    const replacement = `set ${key} = ${values[key]};`;
    const index = lines.findIndex(line => line.trim().startsWith(`set ${key} =`));
    if (index >= 0) lines[index] = replacement;
    else {
      const heading = lines.findIndex(line => line.trim() === '## 引擎参数');
      if (heading >= 0) lines.splice(heading + 1, 0, replacement);
    }
  });
  return lines.join('\n');
}

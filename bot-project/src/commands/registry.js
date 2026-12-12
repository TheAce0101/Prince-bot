const { createOwnerCommands } = require('./owner');
const { createGeneralCommands } = require('./general');
const { createGameCommands } = require('./games');
const { createMediaCommands } = require('./media');

function createCommandRegistry({
  downloadMedia,
  startedAt = Date.now(),
  baseDir,
  mediaFetchers,
  loveStepDelayMs = 700,
  fortuneStepDelayMs = 450,
  rng = Math.random,
} = {}) {
  const registry = {};

  const getCommandCount = () =>
    Object.values(registry).filter((entry) => !entry.isAlias).length;

  Object.assign(
    registry,
    createOwnerCommands({ downloadMedia }),
    createGeneralCommands({
      getCommandCount,
      startedAt,
      baseDir,
      stepDelayMs: loveStepDelayMs,
    }),
    createGameCommands({
      rng,
      stepDelayMs: fortuneStepDelayMs,
    }),
    createMediaCommands({
      baseDir,
      mediaFetchers,
    })
  );

  return registry;
}

module.exports = { createCommandRegistry };

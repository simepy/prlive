// Console logger that starts each line with the local time.

export function createLogger(output = console) {
  const time = () => new Date().toTimeString().slice(0, 8);
  return {
    info: (message) => output.log(`${time()} ${message}`),
    error: (message) => output.error(`${time()} ${message}`),
  };
}

/** "0.7 s", "45 s", "2 min 10 s". */
export function duration(ms) {
  const seconds = ms / 1000;
  if (seconds < 10) return `${seconds.toFixed(1)} s`;
  const total = Math.round(seconds);
  if (total < 60) return `${total} s`;
  return total % 60 ? `${Math.floor(total / 60)} min ${total % 60} s` : `${total / 60} min`;
}

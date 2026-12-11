export function isRepeater(attemptNumber) {
  return Number.isInteger(attemptNumber) && attemptNumber > 1;
}

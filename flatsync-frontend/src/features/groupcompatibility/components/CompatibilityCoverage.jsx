export function CompatibilityCoverage({ comparedMembers = 0, totalActiveMembers = 0, coverageText, limitedComparison = false }) {
  const text = coverageText
    || (comparedMembers === 0
      ? 'Not enough preferences to calculate compatibility.'
      : `Based on ${comparedMembers} of ${totalActiveMembers} household member${totalActiveMembers === 1 ? '' : 's'}.`);

  return (
    <p className={`gc-coverage ${limitedComparison ? 'is-limited' : ''}`}>
      {text}
    </p>
  );
}

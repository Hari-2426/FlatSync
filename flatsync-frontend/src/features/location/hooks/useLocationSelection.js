import { useMemo } from 'react';
import { useLocationContext } from '../context/LocationContext';
import { formatLocationDisplay } from '../utils/locationNormalizer';

export function useLocationSelection() {
  const ctx = useLocationContext();

  const displayLabel = useMemo(
    () =>
      formatLocationDisplay({
        locationMode: ctx.locationMode,
        city: ctx.selectedCity,
        localities: ctx.selectedLocalities,
      }),
    [ctx.locationMode, ctx.selectedCity, ctx.selectedLocalities]
  );

  const navbarLabel = ctx.locationMode === 'CITY' && ctx.selectedCity ? ctx.selectedCity : 'All cities';

  return {
    ...ctx,
    displayLabel,
    navbarLabel,
  };
}

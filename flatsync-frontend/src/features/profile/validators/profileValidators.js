export function validatePersonalInfo({ fullName, mobileNumber, dateOfBirth, occupation, currentCity, bio }) {
  const errors = {};

  const name = (fullName || '').trim();
  if (!name) errors.fullName = 'Full name is required.';
  else if (name.length < 2 || name.length > 80) errors.fullName = 'Name must be between 2 and 80 characters.';

  if (mobileNumber && mobileNumber.trim()) {
    const compact = mobileNumber.replace(/[\s\-()]/g, '');
    if (!/^(?:\+91)?[6-9]\d{9}$/.test(compact)) {
      errors.mobileNumber = 'Enter a valid 10-digit Indian mobile number.';
    }
  }

  if (dateOfBirth) {
    const selected = new Date(dateOfBirth);
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    if (Number.isNaN(selected.getTime()) || selected >= today) {
      errors.dateOfBirth = 'Date of birth must be in the past.';
    }
  }

  if (!occupation) errors.occupation = 'Please select your occupation.';

  const city = (currentCity || '').trim();
  if (!city) errors.currentCity = 'Please enter your current city.';
  else if (city.length < 2) errors.currentCity = 'City must be at least 2 characters.';

  if (bio && bio.length > 300) {
    errors.bio = 'Short bio must be 300 characters or fewer.';
  }

  return errors;
}

export function validateDiscoveryPreferences({ minimumBudget, maximumBudget, moveInDate, flexibleMoveIn }) {
  const errors = {};
  const minVal = minimumBudget === '' || minimumBudget === null || minimumBudget === undefined ? null : Number(minimumBudget);
  const maxVal = maximumBudget === '' || maximumBudget === null || maximumBudget === undefined ? null : Number(maximumBudget);

  if (minVal !== null && (!Number.isFinite(minVal) || minVal < 0)) {
    errors.minimumBudget = 'Minimum budget cannot be negative.';
  }
  if (maxVal !== null && (!Number.isFinite(maxVal) || maxVal < 0)) {
    errors.maximumBudget = 'Maximum budget cannot be negative.';
  }
  if (minVal !== null && maxVal !== null && minVal > maxVal) {
    errors.minimumBudget = 'Minimum budget cannot exceed maximum budget.';
  }

  if (!flexibleMoveIn && moveInDate) {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const chosen = new Date(`${moveInDate}T00:00:00`);
    if (Number.isNaN(chosen.getTime()) || chosen < today) {
      errors.moveInDate = 'Move-in date cannot be in the past.';
    }
  }

  return errors;
}

export function validateAvatarFile(file) {
  if (!file) return 'Please select an image file.';
  const allowed = ['image/jpeg', 'image/png', 'image/webp'];
  if (!allowed.includes(file.type)) {
    return 'Only JPG, JPEG, PNG, and WebP images are supported.';
  }
  if (file.size > 5 * 1024 * 1024) {
    return 'Image file must be 5MB or smaller.';
  }
  return '';
}

export function validateAddress({ addressLine1, addressLine2, currentCity, state, pinCode, country }) {
  const errors = {};

  if (addressLine1 && addressLine1.trim().length > 150) {
    errors.addressLine1 = 'Address line 1 must be 150 characters or fewer.';
  }
  if (addressLine2 && addressLine2.trim().length > 150) {
    errors.addressLine2 = 'Address line 2 must be 150 characters or fewer.';
  }

  const city = (currentCity || '').trim();
  if (!city) {
    errors.currentCity = 'Current city is required.';
  } else if (city.length < 2 || city.length > 100) {
    errors.currentCity = 'Current city must be between 2 and 100 characters.';
  }

  if (state && state.trim().length > 100) {
    errors.state = 'State must be 100 characters or fewer.';
  }

  const isIndia = !country || country.trim().toLowerCase() === 'india';
  const pin = (pinCode || '').replace(/\s+/g, '');
  if (pin) {
    if (isIndia && !/^[1-9]\d{5}$/.test(pin)) {
      errors.pinCode = 'Enter a valid 6-digit Indian PIN code.';
    } else if (pin.length > 10) {
      errors.pinCode = 'PIN code must be 10 characters or fewer.';
    }
  }

  if (country && country.trim().length > 100) {
    errors.country = 'Country must be 100 characters or fewer.';
  }

  return errors;
}

export function validateDiscoveryPreferencesForEdit(
  { minimumBudget, maximumBudget, moveInDate, flexibleMoveIn },
  savedMoveInDate = null
) {
  const errors = {};
  const minVal =
    minimumBudget === '' || minimumBudget === null || minimumBudget === undefined
      ? null
      : Number(minimumBudget);
  const maxVal =
    maximumBudget === '' || maximumBudget === null || maximumBudget === undefined
      ? null
      : Number(maximumBudget);

  if (minVal !== null && (!Number.isFinite(minVal) || minVal < 0)) {
    errors.minimumBudget = 'Minimum budget cannot be negative.';
  }
  if (maxVal !== null && (!Number.isFinite(maxVal) || maxVal < 0)) {
    errors.maximumBudget = 'Maximum budget cannot be negative.';
  }
  if (minVal !== null && maxVal !== null && minVal > maxVal) {
    errors.minimumBudget = 'Minimum budget cannot exceed maximum budget.';
  }

  // Allow keeping an existing saved move-in date even if it has subsequently become a past date
  if (!flexibleMoveIn && moveInDate && moveInDate !== savedMoveInDate) {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const chosen = new Date(`${moveInDate}T00:00:00`);
    if (Number.isNaN(chosen.getTime()) || chosen < today) {
      errors.moveInDate = 'Move-in date cannot be in the past.';
    }
  }

  return errors;
}

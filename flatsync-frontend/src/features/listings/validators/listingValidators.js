import { LISTING_IMAGE_LIMITS } from '../constants/listingOptions';
import { calculateListingCosts } from '../utils/listingCostCalculator';

export function validateSpaceStep(data = {}, savedAvailableFrom = null) {
  const errors = {};
  if (!data.listingType) {
    errors.listingType = 'Choose what you are listing.';
  }
  if (!data.furnishingStatus) {
    errors.furnishingStatus = 'Select furnishing status.';
  }

  if (data.listingType === 'PRIVATE_ROOM' || data.listingType === 'SHARED_ROOM') {
    const unit = data.listingType === 'SHARED_ROOM' ? 'bed' : 'room';
    const v = data.vacancies;
    if (v === '' || v === null || v === undefined || Number(v) < 1) {
      errors.vacancies = `At least 1 available ${unit} is required.`;
    }
  }

  if (data.bhkConfiguration === 'BHK_5_PLUS') {
    const beds = data.bedrooms;
    if (beds !== '' && beds !== null && beds !== undefined && Number(beds) < 5) {
      errors.bedrooms = 'Enter 5 or more bedrooms for 5+ BHK.';
    }
  }

  // Optional fields inside "More property details": validate only when entered
  if (data.bathrooms !== '' && data.bathrooms !== null && data.bathrooms !== undefined && Number(data.bathrooms) < 1) {
    errors.bathrooms = 'Bathroom count must be at least 1.';
  }
  if (
    data.floorNumber !== '' &&
    data.floorNumber !== null &&
    data.floorNumber !== undefined &&
    data.totalFloors !== '' &&
    data.totalFloors !== null &&
    data.totalFloors !== undefined &&
    Number(data.floorNumber) > Number(data.totalFloors)
  ) {
    errors.floorNumber = 'Floor number cannot exceed total floors.';
  }

  if (!data.availableImmediately) {
    if (!data.availableFrom) {
      errors.availableFrom = 'Pick a move-in date or choose Now.';
    } else if (data.availableFrom !== savedAvailableFrom) {
      const today = new Date();
      today.setHours(0, 0, 0, 0);
      const chosen = new Date(`${data.availableFrom}T00:00:00`);
      if (Number.isNaN(chosen.getTime()) || chosen < today) {
        errors.availableFrom = 'Availability date cannot be in the past.';
      }
    }
  }

  const desc = (data.description || '').trim();
  if (desc.length > 2000) {
    errors.description = 'Description must be 2000 characters or fewer.';
  }

  return errors;
}

export function validateLocationRentStep(location = {}, pricing = {}) {
  const errors = {};
  if (!(location.city || '').trim()) {
    errors.city = 'City is required.';
  }
  if (!(location.locality || '').trim()) {
    errors.locality = 'Locality is required.';
  }

  const isIndia = !location.country || location.country.trim().toLowerCase() === 'india';
  const pin = (location.pinCode || '').replace(/\s+/g, '');
  if (pin && isIndia && !/^[1-9]\d{5}$/.test(pin)) {
    errors.pinCode = 'Enter a valid 6-digit Indian PIN code.';
  }

  const rent =
    pricing.monthlyRent === '' || pricing.monthlyRent === null || pricing.monthlyRent === undefined
      ? null
      : Number(pricing.monthlyRent);
  if (rent === null || !Number.isFinite(rent) || rent <= 0) {
    errors.monthlyRent = 'Monthly rent must be greater than zero.';
  }

  for (const [key, label] of [
    ['securityDeposit', 'Security deposit'],
    ['maintenanceCharges', 'Maintenance charges'],
    ['brokerageCharges', 'Brokerage charges'],
    ['otherCharges', 'Other charges'],
  ]) {
    const val = pricing[key];
    if (val !== '' && val !== null && val !== undefined && Number(val) < 0) {
      errors[key] = `${label} cannot be negative.`;
    }
  }

  if (pricing.electricityChargeType === 'FIXED') {
    const val = pricing.electricityAmount;
    if (val === '' || val === null || val === undefined || Number(val) < 0) {
      errors.electricityAmount = 'Enter a valid fixed monthly electricity amount.';
    }
  }

  if (pricing.waterChargeType === 'FIXED') {
    const val = pricing.waterAmount;
    if (val === '' || val === null || val === undefined || Number(val) < 0) {
      errors.waterAmount = 'Enter a valid fixed monthly water amount.';
    }
  }

  return errors;
}

export function validateListingImageFile(file) {
  if (!file) return 'Please choose an image file.';
  if (!LISTING_IMAGE_LIMITS.allowedTypes.includes(file.type)) {
    return 'Only JPEG, PNG, and WebP images are supported.';
  }
  if (file.size > LISTING_IMAGE_LIMITS.maxBytes) {
    return 'Each image must be 5 MB or smaller.';
  }
  return '';
}

export function computeLivePricingSummary(pricing = {}) {
  const calc = calculateListingCosts(pricing);
  return {
    ...calc,
    estimatedMonthlyCost: calc.monthlyCost,
    estimatedMoveInCost: calc.moveInCost,
  };
}

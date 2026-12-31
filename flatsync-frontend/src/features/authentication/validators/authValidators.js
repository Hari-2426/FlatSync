/**
 * Reusable validation helpers for FlatSync authentication forms.
 */

const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;

export function validateEmail(email) {
  const value = email.trim();
  if (!value) return 'Please enter your email address.';
  if (!EMAIL_PATTERN.test(value)) return 'Please enter a valid email address.';
  return '';
}

export function validateFullName(name) {
  const value = name.trim();
  if (!value) return 'Please enter your full name.';
  if (value.length < 2) return 'Name must be at least 2 characters.';
  if (value.length > 80) return 'Name must be fewer than 80 characters.';
  return '';
}

export function evaluatePasswordStrength(password = '') {
  const checks = {
    length: password.length >= 12,
    uppercase: /[A-Z]/.test(password),
    lowercase: /[a-z]/.test(password),
    number: /\d/.test(password),
    special: /[^A-Za-z0-9]/.test(password),
  };

  let score = 0;
  if (checks.length) score += 1;
  if (checks.uppercase && checks.lowercase) score += 1;
  if (checks.number) score += 1;
  if (checks.special) score += 1;

  if (!password) {
    return { score: 0, label: '', tone: 'empty', checks };
  }
  if (score <= 1) {
    return { score: 1, label: 'Weak', tone: 'weak', checks };
  }
  if (score === 2) {
    return { score: 2, label: 'Fair', tone: 'fair', checks };
  }
  if (score === 3) {
    return { score: 3, label: 'Good', tone: 'good', checks };
  }
  return { score: 4, label: 'Strong', tone: 'strong', checks };
}

export function validatePassword(password, { requireStrong = false } = {}) {
  if (!password) return 'Please enter a password.';
  if (requireStrong) {
    if (password.length < 12) return 'Password must be at least 12 characters.';
    if (!/[A-Z]/.test(password) || !/[a-z]/.test(password)) {
      return 'Include both uppercase and lowercase letters.';
    }
    if (!/\d/.test(password)) return 'Include at least one number.';
  }
  return '';
}

export function validateConfirmPassword(password, confirmPassword) {
  if (!confirmPassword) return 'Please confirm your password.';
  if (password !== confirmPassword) return 'Passwords do not match.';
  return '';
}

export function validateOtp(otp = '') {
  if (!/^\d{6}$/.test(otp)) return 'Enter the complete 6-digit code.';
  return '';
}

export function validateLoginForm({ email, password }) {
  const errors = {};
  const emailErr = validateEmail(email);
  const passwordErr = validatePassword(password);
  if (emailErr) errors.email = emailErr;
  if (passwordErr) errors.password = passwordErr;
  return errors;
}

export function validateSignUpForm({ fullName, email, password, confirmPassword }) {
  const errors = {};
  const nameErr = validateFullName(fullName);
  const emailErr = validateEmail(email);
  const passwordErr = validatePassword(password, { requireStrong: true });
  const confirmErr = validateConfirmPassword(password, confirmPassword);
  if (nameErr) errors.fullName = nameErr;
  if (emailErr) errors.email = emailErr;
  if (passwordErr) errors.password = passwordErr;
  if (confirmErr) errors.confirmPassword = confirmErr;
  return errors;
}

export function validateResetPasswordForm({ password, confirmPassword }) {
  const errors = {};
  const passwordErr = validatePassword(password, { requireStrong: true });
  const confirmErr = validateConfirmPassword(password, confirmPassword);
  if (passwordErr) errors.password = passwordErr;
  if (confirmErr) errors.confirmPassword = confirmErr;
  return errors;
}

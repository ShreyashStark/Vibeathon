export function validateEmail(email) {
  const value = email.trim()
  if (!value) {
    return 'Please enter your email address.'
  }
  if (!/^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(value)) {
    return 'Please enter a valid email address.'
  }
  if (value.length > 255) {
    return 'Email must be at most 255 characters'
  }
  return ''
}

export function validateFullName(name) {
  const value = name.trim()
  if (!value) {
    return 'Full name is required'
  }
  if (value.length > 100) {
    return 'Full name must be at most 100 characters'
  }
  if (!/^[A-Za-z]+(?: [A-Za-z]+)*$/.test(value)) {
    return 'Full name can contain only letters and spaces.'
  }
  return ''
}

export function validatePhoneDigits(phone) {
  if (!phone) {
    return 'Please enter a phone number.'
  }
  if (!/^\d{10}$/.test(phone)) {
    return 'Phone number must be exactly 10 digits.'
  }
  return ''
}

export function validatePassword(password) {
  if (!password) {
    return 'Please enter a password.'
  }
  if (password.length < 8 || !/[A-Za-z]/.test(password) || !/\d/.test(password)) {
    return 'Use at least 8 characters, including a letter and a number.'
  }
  if (password.length > 72) {
    return 'Password must be at most 72 characters'
  }
  return ''
}

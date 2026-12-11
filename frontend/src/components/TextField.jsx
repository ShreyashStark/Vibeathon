export default function TextField({
  id,
  label,
  type = 'text',
  value,
  onChange,
  autoComplete,
  error,
  inputMode,
  required = false,
}) {
  return (
    <div className="field">
      <label htmlFor={id}>
        {label}
        {required ? <span className="asterisk" aria-hidden="true"> *</span> : null}
      </label>
      <input
        id={id}
        type={type}
        value={value}
        onChange={onChange}
        autoComplete={autoComplete}
        inputMode={inputMode}
        aria-invalid={Boolean(error)}
        aria-describedby={error ? `${id}-error` : undefined}
        required={required}
      />
      {error ? (
        <p id={`${id}-error`} className="field-error">
          {error}
        </p>
      ) : null}
    </div>
  )
}

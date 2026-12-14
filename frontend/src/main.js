
import './style.css'
import { getCurrentUser, login } from './services/authService.js'
import { renderDashboard } from './pages/dashboard.js'

window.addEventListener('app:session-expired', () => {
  window.location.reload()
})

document.querySelector('#app').innerHTML = `
  <main class="login-container">

    <section class="branding-section">
      <div class="brand-content">
        <div class="brand-logo">M</div>

        <h1>Meeting & Task Planner</h1>

        <p class="brand-description">
          Organize your projects, manage your team's tasks,
          and make every meeting productive.
        </p>

        <div class="brand-features">
          <div class="feature">
            <span class="feature-icon">✓</span>
            <span>Project and task management</span>
          </div>
          <div class="feature">
            <span class="feature-icon">✓</span>
            <span>Team collaboration</span>
          </div>
          <div class="feature">
            <span class="feature-icon">✓</span>
            <span>Smart employee recommendations</span>
          </div>
        </div>
      </div>

      <p class="branding-footer">Work smarter. Stay organized.</p>
    </section>

    <section class="login-section">
      <div class="login-card">

        <div class="mobile-logo">M</div>

        <p class="welcome-label">WELCOME BACK</p>
        <h2>Sign in to your account</h2>

        <p class="login-description">
          Enter your credentials to access your workspace.
        </p>

        <form id="loginForm">

          <div class="form-group">
            <label for="email">Email address</label>
            <input
              type="email"
              id="email"
              name="email"
              placeholder="you@company.com"
              autocomplete="email"
              required
            />
          </div>

          <div class="form-group">
            <label for="password">Password</label>

            <div class="password-wrapper">
              <input
                type="password"
                id="password"
                name="password"
                placeholder="Enter your password"
                autocomplete="current-password"
                required
              />

              <button
                type="button"
                id="togglePassword"
                class="password-toggle"
              >Show</button>
            </div>
          </div>

          <div class="form-options">
            <label class="remember-option">
              <input type="checkbox" id="rememberMe" />
              <span>Remember me</span>
            </label>

            <a href="#" id="forgotPassword">Forgot password?</a>
          </div>

          <p id="loginMessage" class="login-message"
             aria-live="polite"></p>

          <button type="submit" id="loginButton" class="login-button">
            Sign in <span aria-hidden="true">→</span>
          </button>

        </form>

        <p class="login-footer">
          Secure access to your team's workspace.
        </p>

      </div>
    </section>

  </main>
`

// Password visibility
const passwordInput = document.querySelector('#password')
const togglePassword = document.querySelector('#togglePassword')

togglePassword.addEventListener('click', () => {
  const showPassword = passwordInput.type === 'password'

  passwordInput.type = showPassword ? 'text' : 'password'
  togglePassword.textContent = showPassword ? 'Hide' : 'Show'
})

// Login form
const loginForm = document.querySelector('#loginForm')
const loginMessage = document.querySelector('#loginMessage')
const loginButton = document.querySelector('#loginButton')
let loginAttemptStarted = false

loginForm.addEventListener('submit', async (event) => {
  event.preventDefault()
  loginAttemptStarted = true

  const email = document.querySelector('#email').value.trim()
  const password = passwordInput.value

  loginMessage.textContent = ''
  loginMessage.className = 'login-message'

  loginButton.disabled = true
  loginButton.textContent = 'Signing in...'

  try {
    const user = await login(email, password)
renderDashboard(user)

  } catch (error) {
    loginMessage.textContent = error.message
    loginMessage.className = 'login-message'

  } finally {
    loginButton.disabled = false
    loginButton.innerHTML = 'Sign in <span aria-hidden="true">→</span>'
  }
})

// Forgot password
document.querySelector('#forgotPassword').addEventListener('click', (event) => {
  event.preventDefault()

  loginMessage.textContent =
    'Password reset is not available yet. Please contact your administrator.'

  loginMessage.className = 'login-message'
})

// Restore the dashboard from the HttpOnly authentication cookie after reload.
getCurrentUser()
  .then(user => {
    if (user && !loginAttemptStarted) {
      renderDashboard(user)
    }
  })
  .catch(error => {
    loginMessage.textContent = 'Could not verify your current session. Please sign in.'
    console.warn('Unable to restore the current session:', error)
  })

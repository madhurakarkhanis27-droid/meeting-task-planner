import './style.css'
import { getCurrentSession, getCurrentUser, login, logout } from './services/authService.js'
import { resetSessionExpiredState } from './services/apiErrors.js'
import { renderDashboard } from './pages/dashboard.js'

const app = document.querySelector('#app')
let loginAttemptStarted = false
let sessionExpired = false
let sessionRecoveryInProgress = false
let sessionCleanupPromise = Promise.resolve()

function renderLogin(message = '') {
  app.innerHTML = `
    <main class="login-container">
      <section class="branding-section">
        <div class="brand-content">
          <div class="brand-logo">M</div>
          <h1>Meeting &amp; Task Planner</h1>
          <p class="brand-description">Organize your projects, manage your team's tasks, and make every meeting productive.</p>
          <div class="brand-features">
            <div class="feature"><span class="feature-icon">✓</span><span>Project and task management</span></div>
            <div class="feature"><span class="feature-icon">✓</span><span>Team collaboration</span></div>
            <div class="feature"><span class="feature-icon">✓</span><span>Smart employee recommendations</span></div>
          </div>
        </div>
        <p class="branding-footer">Work smarter. Stay organized.</p>
      </section>
      <section class="login-section">
        <div class="login-card">
          <div class="mobile-logo">M</div>
          <p class="welcome-label">WELCOME BACK</p>
          <h2>Sign in to your account</h2>
          <p class="login-description">Enter your credentials to access your workspace.</p>
          <form id="loginForm">
            <div class="form-group">
              <label for="email">Email address</label>
              <input type="email" id="email" name="email" placeholder="you@company.com" autocomplete="email" required />
            </div>
            <div class="form-group">
              <label for="password">Password</label>
              <div class="password-wrapper">
                <input type="password" id="password" name="password" placeholder="Enter your password" autocomplete="current-password" required />
                <button type="button" id="togglePassword" class="password-toggle">Show</button>
              </div>
            </div>
            <div class="form-options">
              <label class="remember-option"><input type="checkbox" id="rememberMe" /><span>Remember me</span></label>
              <a href="#" id="forgotPassword">Forgot password?</a>
            </div>
            <p id="loginMessage" class="login-message" aria-live="polite">${message}</p>
            <button type="submit" id="loginButton" class="login-button">Sign in <span aria-hidden="true">→</span></button>
          </form>
          <p class="login-footer">Secure access to your team's workspace.</p>
        </div>
      </section>
    </main>
  `

  const passwordInput = document.querySelector('#password')
  document.querySelector('#togglePassword').addEventListener('click', event => {
    const showPassword = passwordInput.type === 'password'
    passwordInput.type = showPassword ? 'text' : 'password'
    event.currentTarget.textContent = showPassword ? 'Hide' : 'Show'
  })

  document.querySelector('#loginForm').addEventListener('submit', async event => {
    event.preventDefault()
    loginAttemptStarted = true
    const email = document.querySelector('#email').value.trim()
    const password = passwordInput.value
    const loginMessage = document.querySelector('#loginMessage')
    const loginButton = document.querySelector('#loginButton')

    loginMessage.textContent = ''
    loginMessage.className = 'login-message'
    loginButton.disabled = true
    loginButton.textContent = 'Signing in...'

    try {
      await sessionCleanupPromise
      const user = await login(email, password)
      sessionExpired = false
      resetSessionExpiredState()
      renderDashboard(user)
    } catch (error) {
      loginMessage.textContent = error.message
    } finally {
      loginButton.disabled = false
      loginButton.innerHTML = 'Sign in <span aria-hidden="true">→</span>'
    }
  })

  document.querySelector('#forgotPassword').addEventListener('click', event => {
    event.preventDefault()
    document.querySelector('#loginMessage').textContent =
      'Password reset is not available yet. Please contact your administrator.'
  })
}

function clearReadableSessionCookie() {
  document.cookie = 'XSRF-TOKEN=; Max-Age=0; Path=/; SameSite=Lax'
}

renderLogin()

window.addEventListener('app:session-expired', () => {
  if (sessionExpired || sessionRecoveryInProgress) return
  sessionRecoveryInProgress = true

  void (async () => {
    try {
      const session = await getCurrentSession()

      if (session.user && session.refreshed) {
        // The access token expired, but the refresh cookie restored the session.
        sessionExpired = false
        renderDashboard(session.user)
        window.setTimeout(() => {
          sessionRecoveryInProgress = false
          resetSessionExpiredState()
        }, 1500)
        return
      }

      if (session.user) {
        // This request was denied, but the authentication session is still valid.
        // Preserve it instead of revoking the refresh token.
        sessionRecoveryInProgress = false
        window.setTimeout(resetSessionExpiredState, 1500)
        return
      }
    } catch (error) {
      console.warn('Unable to verify or refresh the current session:', error)
    }

    sessionExpired = true
    loginAttemptStarted = true
    clearReadableSessionCookie()
    renderLogin('Your session has expired. Please sign in again.')

    // Only revoke cookies after both session verification and refresh failed.
    sessionCleanupPromise = logout().catch(() => {
      // Keep the login screen available even if the server cannot be reached.
    })
    sessionRecoveryInProgress = false
  })()
})

// Restore the dashboard from the HttpOnly authentication cookie after reload.
getCurrentUser()
  .then(user => {
    if (user && !loginAttemptStarted && !sessionExpired) {
      renderDashboard(user)
    }
  })
  .catch(error => {
    if (sessionExpired || loginAttemptStarted) return
    const loginMessage = document.querySelector('#loginMessage')
    if (loginMessage) loginMessage.textContent = 'Could not verify your current session. Please sign in.'
    console.warn('Unable to restore the current session:', error)
  })

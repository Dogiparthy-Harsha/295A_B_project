import { useState } from 'react';
import { API_BASE_URL } from '../api/visionClaw';
import {
  Loader,
  Lock,
  User,
  Mail,
  Phone,
  ArrowRight,
  Eye,
  EyeOff,
  Sparkles
} from 'lucide-react';
import '../index.css';

export default function AuthScreen({ onAuthSuccess }) {
  const [isLogin, setIsLogin] = useState(true);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [showPassword, setShowPassword] = useState(false);
  const [formData, setFormData] = useState({
    username: '',
    password: '',
    email: '',
    phone_number: ''
  });

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    setError(null);

    const endpoint = isLogin ? '/login' : '/register';

    const payload = isLogin
      ? new URLSearchParams({
          username: formData.username,
          password: formData.password
        })
      : JSON.stringify({
          username: formData.username,
          password: formData.password,
          email: formData.email,
          phone_number: formData.phone_number
        });

    const headers = isLogin
      ? { 'Content-Type': 'application/x-www-form-urlencoded' }
      : { 'Content-Type': 'application/json' };

    try {
      const response = await fetch(`${API_BASE_URL}${endpoint}`, {
        method: 'POST',
        headers,
        body: payload
      });

      const contentType = response.headers.get('content-type') || '';
      let data = null;

      try {
        data = contentType.includes('application/json')
          ? await response.json()
          : await response.text();
      } catch {
        data = null;
      }

      if (!response.ok) {
        const message =
          typeof data === 'object' && data !== null
            ? data.detail || data.message || 'Authentication failed'
            : data || 'Authentication failed';

        throw new Error(message);
      }

      const token = data?.access_token;

      if (!token) {
        throw new Error('Authentication succeeded, but no access token was returned.');
      }

      localStorage.setItem('auth_token', token);
      onAuthSuccess(token);
    } catch (err) {
      setError(err.message || 'Something went wrong. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  const switchMode = (loginMode) => {
    setIsLogin(loginMode);
    setError(null);
  };

  return (
    <div className="relative flex min-h-screen w-full items-center justify-center overflow-hidden bg-black text-white">
      {/* Background Gradients */}
      <div
        className="absolute inset-0"
        style={{
          background: `
            radial-gradient(circle at 12% 18%, rgba(139, 92, 246, 0.15), transparent 35%),
            radial-gradient(circle at 88% 14%, rgba(236, 72, 153, 0.1), transparent 35%),
            radial-gradient(circle at 50% 100%, rgba(59, 130, 246, 0.1), transparent 40%),
            linear-gradient(135deg, #05060a 0%, #090b14 45%, #030303 100%)
          `
        }}
      />

      {/* Grid Pattern */}
      <div
        className="absolute inset-0 opacity-[0.03]"
        style={{
          backgroundImage: `
            linear-gradient(rgba(255,255,255,0.7) 1px, transparent 1px),
            linear-gradient(90deg, rgba(255,255,255,0.7) 1px, transparent 1px)
          `,
          backgroundSize: '48px 48px'
        }}
      />

      <div className="absolute top-1/4 h-96 w-96 -translate-x-1/2 -translate-y-1/2 rounded-full bg-violet-600/10 blur-[100px]" />
      <div className="absolute right-0 top-1/3 h-96 w-96 translate-x-1/3 rounded-full bg-fuchsia-500/10 blur-[100px]" />

      {/* Main Centered Container */}
      <div className="relative z-10 w-full max-w-[440px] px-6 py-12">
        {/* Title Header */}
        <div className="mb-10 text-center">
          <div className="mb-4 inline-flex items-center gap-2 rounded-full border border-white/5 bg-white/5 px-4 py-1.5 text-xs font-medium uppercase tracking-widest text-white/60 shadow-lg backdrop-blur-md transition hover:bg-white/10">
            <Sparkles className="h-3.5 w-3.5 text-fuchsia-400" />
            AR Shopping Assistant
          </div>
          <h1 className="text-4xl font-black tracking-tight drop-shadow-sm">
            CARTLOG
            <span className="bg-gradient-to-r from-violet-300 via-fuchsia-300 to-pink-300 bg-clip-text pl-2 text-transparent">
              AI
            </span>
          </h1>
        </div>

        {/* Auth Floating Card */}
        <div 
          className="overflow-hidden rounded-3xl border border-white/5 bg-white/5 p-8 shadow-2xl backdrop-blur-xl"
          style={{ boxShadow: '0 30px 100px -20px rgba(139, 92, 246, 0.15)' }}
        >
          {/* Toggle Switches */}
          <div className="mb-8 rounded-2xl bg-black/40 p-1.5 ring-1 ring-white/5">
            <div className="grid grid-cols-2 gap-1 relative">
              <button
                type="button"
                onClick={() => switchMode(true)}
                className={`relative rounded-xl px-4 py-3 text-sm font-semibold tracking-wide transition-all duration-300 ${
                  isLogin
                    ? 'bg-white text-black shadow-md'
                    : 'text-white/50 hover:text-white'
                }`}
              >
                Log In
              </button>
              <button
                type="button"
                onClick={() => switchMode(false)}
                className={`relative rounded-xl px-4 py-3 text-sm font-semibold tracking-wide transition-all duration-300 ${
                  !isLogin
                    ? 'bg-white text-black shadow-md'
                    : 'text-white/50 hover:text-white'
                }`}
              >
                Sign Up
              </button>
            </div>
          </div>

          <div className="mb-8 text-center">
            <h2 className="text-2xl font-bold tracking-tight text-white/90">
              {isLogin ? 'Welcome back' : 'Create account'}
            </h2>
          </div>

          {error && (
            <div className="mb-6 flex items-center justify-center rounded-xl border border-rose-500/20 bg-rose-500/10 px-4 py-3 text-center text-sm font-medium text-rose-200 backdrop-blur-sm">
              {error}
            </div>
          )}

          <form onSubmit={handleSubmit} className="flex flex-col gap-5">
            <div>
              <div className="group relative">
                <User className="pointer-events-none absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 text-white/40 transition group-focus-within:text-violet-400" />
                <input
                  type="text"
                  placeholder="Username"
                  required
                  className="w-full rounded-2xl border border-white/5 bg-white/5 py-3.5 text-sm text-white outline-none transition placeholder:text-white/30 focus:border-violet-400/30 focus:bg-white/10 focus:ring-4 focus:ring-violet-500/10"
                  style={{ paddingLeft: '3rem', paddingRight: '1rem' }}
                  value={formData.username}
                  onChange={(e) =>
                    setFormData({ ...formData, username: e.target.value })
                  }
                />
              </div>
            </div>

            {!isLogin && (
              <>
                <div className="group relative anim-drop">
                  <Mail className="pointer-events-none absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 text-white/40 transition group-focus-within:text-fuchsia-400" />
                  <input
                    type="email"
                    placeholder="Email Address"
                    required
                    className="w-full rounded-2xl border border-white/5 bg-white/5 py-3.5 text-sm text-white outline-none transition placeholder:text-white/30 focus:border-fuchsia-400/30 focus:bg-white/10 focus:ring-4 focus:ring-fuchsia-500/10"
                    style={{ paddingLeft: '3rem', paddingRight: '1rem' }}
                    value={formData.email}
                    onChange={(e) =>
                      setFormData({ ...formData, email: e.target.value })
                    }
                  />
                </div>

                <div className="group relative anim-drop" style={{ animationDelay: '0.05s' }}>
                  <Phone className="pointer-events-none absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 text-white/40 transition group-focus-within:text-pink-400" />
                  <input
                    type="tel"
                    placeholder="Phone Number (WhatsApp)"
                    required
                    className="w-full rounded-2xl border border-white/5 bg-white/5 py-3.5 text-sm text-white outline-none transition placeholder:text-white/30 focus:border-pink-400/30 focus:bg-white/10 focus:ring-4 focus:ring-pink-500/10"
                    style={{ paddingLeft: '3rem', paddingRight: '1rem' }}
                    value={formData.phone_number}
                    onChange={(e) =>
                      setFormData({ ...formData, phone_number: e.target.value })
                    }
                  />
                </div>
              </>
            )}

            <div>
              <div className="group relative">
                <Lock className="pointer-events-none absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 text-white/40 transition group-focus-within:text-violet-400" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  placeholder="Password"
                  required
                  className="w-full rounded-2xl border border-white/5 bg-white/5 py-3.5 text-sm text-white outline-none transition placeholder:text-white/30 focus:border-violet-400/30 focus:bg-white/10 focus:ring-4 focus:ring-violet-500/10"
                  style={{ paddingLeft: '3rem', paddingRight: '3rem' }}
                  value={formData.password}
                  onChange={(e) =>
                    setFormData({ ...formData, password: e.target.value })
                  }
                />
                <button
                  type="button"
                  onClick={() => setShowPassword(!showPassword)}
                  className="absolute right-3 top-1/2 flex h-9 w-9 -translate-y-1/2 items-center justify-center rounded-xl text-white/30 transition hover:bg-white/10 hover:text-white/80"
                >
                  {showPassword ? (
                    <EyeOff className="h-4 w-4" />
                  ) : (
                    <Eye className="h-4 w-4" />
                  )}
                </button>
              </div>
            </div>

            <button
              type="submit"
              disabled={loading}
              className="group mt-4 flex w-full items-center justify-center gap-2 rounded-2xl bg-white px-4 py-4 text-sm font-bold tracking-wide text-black shadow-lg shadow-white/10 transition-all hover:scale-[1.02] hover:bg-white hover:shadow-white/20 active:scale-[0.98] disabled:pointer-events-none disabled:opacity-70"
            >
              {loading ? (
                <Loader className="h-5 w-5 animate-spin text-black" />
              ) : (
                <>
                  {isLogin ? 'Enter CartlogAI' : 'Launch Account'}
                  <ArrowRight className="h-4 w-4 transition-transform group-hover:translate-x-1" />
                </>
              )}
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}

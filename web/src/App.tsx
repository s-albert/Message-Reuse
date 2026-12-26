import './App.css'

function App() {
  return (
    <main className="app">
      <header>
        <img src={`${import.meta.env.BASE_URL}icon-192.png`} width="64" height="64" alt="" />
        <div>
          <p className="eyebrow">Message Reuse</p>
          <h1>Your messages, ready to reuse.</h1>
        </div>
      </header>
      <section aria-labelledby="migration-title">
        <h2 id="migration-title">The web app is under construction</h2>
        <p>
          Message editing, import, sharing and AI are not available here yet.
          Continue using the Android app for your saved messages.
        </p>
      </section>
    </main>
  )
}

export default App

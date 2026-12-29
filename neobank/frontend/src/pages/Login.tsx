import {type FormEvent, useState} from "react";
import {apiFetch, getErrorMessage} from '../api/clients';
import {useAuth} from "../auth/AuthContext.tsx";
import {Link, useNavigate} from "react-router-dom";

export default function Login() {

    const { login } = useAuth()
    const navigate = useNavigate()

    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState("");

    async function handleLogin(e: FormEvent<HTMLFormElement>) {
        e.preventDefault();

        setError("");
        try {
            const data = await apiFetch<{ token: string }>("/api/auth/login", {
                method: "POST",
                body: JSON.stringify({ email, password }),
            });

            login(data.token)
            navigate('/accounts')

        } catch (exception) {
            setError(getErrorMessage(exception))
        }
    }

    return (
        <form className="auth-card" onSubmit={handleLogin}>
            <input type="email" value={email} onChange={e => setEmail(e.target.value)} placeholder="E-mail" required />
            <input type="password" value={password} onChange={e => setPassword(e.target.value)} placeholder="Password" required />
            <button type="submit">Log in</button>
            {error && <p className="error">{error}</p>}
            <p className="auth-switch">No account yet? <Link to="/register">Sign up</Link></p>
        </form>

    )

}



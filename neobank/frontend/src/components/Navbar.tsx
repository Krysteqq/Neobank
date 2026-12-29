import {Link, useNavigate} from "react-router-dom";
import {useAuth} from "../auth/AuthContext.tsx";

export default function Navbar() {

    const { logout } = useAuth();
    const navigate = useNavigate();

    function handleLogOut() {
        logout();
        navigate("/login");
    }
    
    return (
        <nav className="navbar">
            <Link to="/accounts">Accounts</Link>
            <Link to="/exchange">Exchange</Link>
            <Link to="/history">History</Link>
            <Link to="/notifications">Notifications</Link>
            <Link to="/transfer">Transfer</Link>

            <button onClick={handleLogOut}>Log out</button>
        </nav>
    )
}
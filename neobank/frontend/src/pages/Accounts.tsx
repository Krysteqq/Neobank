import {type FormEvent, useState} from "react";
import {apiFetch, getErrorMessage} from "../api/clients.ts";
import type { Account } from "../types.ts"
import {formatMoney} from "../utils/format.ts";
import {useFetch} from "../hook/useFetch.ts";

const CURRENCIES = ["PLN", "USD", "EUR"];

export default function Accounts() {

    const { data, setData, loading, error } = useFetch<Account[]>("/api/accounts");
    const accounts = data ?? [];

    const [currency, setCurrency] = useState(CURRENCIES[0]);
    const [createError, setCreateError] = useState("");
    const [creating, setCreating] = useState(false);

    async function handleCreate(e: FormEvent<HTMLFormElement>) {
        e.preventDefault();
        setCreateError("");
        setCreating(true);

        try {
            const created = await apiFetch<Account>("/api/accounts", {
                method: "POST",
                body: JSON.stringify({ currency })
            })

            setData((prev) => [...(prev ?? []), created]);
        } catch (exception) {
            setCreateError(getErrorMessage(exception))
        } finally {
            setCreating(false);
        }
    }

    return (
        <div className="accounts">
            <form className="accounts-create" onSubmit={handleCreate}>
                <label htmlFor="currency">Currency: </label>
                <select id="currency" value={currency}
                        onChange={(e) => setCurrency(e.target.value)}>
                    {CURRENCIES.map((curr) => (
                        <option key={curr} value={curr}>{curr}</option>
                    ))}
                </select>
                <button type="submit" disabled={creating}>
                    {creating ? "Creating..." : "Create new account"}
                </button>
            </form>
            {createError && <p className="error">{createError}</p>}

            {loading && <p>Loading...</p>}
            {error && <p className="error">{error}</p>}
            {!loading && !error && accounts.length === 0 && (
                <p>You do not have any accounts.</p>
            )}

            <ul className="accounts-list">
                {accounts.map((a) => (
                    <li key={a.id} className="account">
                        <span className="account__id">Account #{a.id}:</span>{" "}
                        <span className="account__balance">{formatMoney(a.balance, a.currency)}</span>
                    </li>
                ))}
            </ul>
        </div>
    );
}
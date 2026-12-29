import {type FormEvent, useRef, useState} from "react";
import {ApiError, apiFetch, getErrorMessage} from "../api/clients.ts";
import type { Account, ExchangeResponse } from "../types.ts"
import {useFetch} from "../hook/useFetch.ts";

export default function Exchange() {

    const { data, loading: loadingAccounts, error: loadError, reload } =
        useFetch<Account[]>("/api/accounts");
    const accounts = data ?? [];

    const [error, setError] = useState("");
    const [submitting, setSubmitting] = useState(false);
    const [success, setSuccess] = useState("");

    const [selectedFrom, setSelectedFrom] = useState("");
    const [selectedTo, setSelectedTo] = useState("");

    const fromAccountId = selectedFrom || accounts[0]?.id || "";
    const toAccountId = selectedTo || accounts[1]?.id || "";

    const [amount, setAmount] = useState("");

    function newKey() {
        idempotencyKey.current = crypto.randomUUID();
    }

    const idempotencyKey = useRef(crypto.randomUUID());

    async function handleSubmit(e: FormEvent<HTMLFormElement>) {
        e.preventDefault();

        setError("");
        setSuccess("");

        if (!fromAccountId || !toAccountId || !amount) {
            setError("Fill in all fields!");
            return;
        }
        if (fromAccountId === toAccountId) {
            setError("From account and to account have to be different");
            return;
        }
        if (Number(amount) <= 0) {
            setError("Amount should be more than 0!");
            return;
        }

        const from = accounts.find((a) => a.id === fromAccountId);
        const to = accounts.find((a) => a.id === toAccountId);
        if (from && to && from.currency === to.currency) {
            setError("Accounts must have different currencies");
            return;
        }

        setSubmitting(true);

        try {
            const result = await apiFetch<ExchangeResponse>("/api/exchanges", {
                method: "POST",
                headers: {"Idempotency-Key": idempotencyKey.current},
                body: JSON.stringify({
                    fromAccountId,
                    toAccountId,
                    amount: Number(amount)
                })
            });

            setSuccess(
                `Exchanged ${result.fromAmount} ${result.fromCurrency} ` +
                `to ${result.toAmount} ${result.toCurrency} (rate ${result.rate})`
            );
            setAmount("");
            idempotencyKey.current = crypto.randomUUID();
            reload();
        } catch (exception) {
            if (exception instanceof ApiError && exception.status === 429) {
                setError("Too many attempts, try again later");
            } else {
                setError(getErrorMessage(exception));
            }
        } finally {
            setSubmitting(false);
        }

    }

    if (loadingAccounts && !data) return <p>Loading…</p>;

    return (
        <form className="form-panel" onSubmit={handleSubmit}>

            <label htmlFor="from">From Account: </label>
            <select id="from" value={fromAccountId}
                    onChange={event => { setSelectedFrom(event.target.value); newKey(); }}>
                {accounts.map((a) => (
                    <option key={a.id} value={a.id}>
                        {a.id.slice(0, 8)}… ({a.balance} {a.currency})
                    </option>
                ))}
            </select>

            <label htmlFor="to">To Account: </label>
            <select id="to" value={toAccountId}
                    onChange={event => { setSelectedTo(event.target.value); newKey(); }}>
                {accounts.map((a) => (
                    <option key={a.id} value={a.id}>
                        {a.id.slice(0, 8)}… ({a.balance} {a.currency})
                    </option>
                ))}
            </select>

            <label htmlFor="amount">Transfer amount: </label>
            <input type="number" id="amount" value={amount} step={"0.01"}
                   onChange={event => { setAmount(event.target.value); newKey(); }}/>

            {(error || loadError) && <p className="error">{error || loadError}</p>}
            {success && <p className="success">{success}</p>}

            <button type={"submit"} disabled={submitting}>
                {submitting ? "Sending..." : "Send"}
            </button>

        </form>
    )

}
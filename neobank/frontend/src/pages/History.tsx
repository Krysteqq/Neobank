import {useState} from "react";
import type { TransferItem, Page } from "../types.ts"
import {formatDate, formatMoney} from "../utils/format.ts";
import {useFetch} from "../hook/useFetch.ts";

export default function History() {

    const [page, setPage] = useState(0);
    const { data, loading, error } = useFetch<Page<TransferItem>>(
        `/api/transfers?page=${page}&size=10`
    );

    const items = data?.items ?? [];
    const totalPages = data ? Math.max(1, Math.ceil(data.totalElements / data.size)) : 1;

    if (error) return <p className="error">{error}</p>

    return (
        <div className="history">
            {loading && <p>Ładowanie…</p>}

            {!loading && items.length === 0 && <p>Brak transakcji.</p>}

            {items.length > 0 && (
                <table className="history-table">
                    <thead>
                    <tr>
                        <th>Data</th>
                        <th>Kierunek</th>
                        <th>Z konta</th>
                        <th>Na konto</th>
                        <th>Kwota</th>
                        <th>Status</th>
                    </tr>
                    </thead>
                    <tbody>
                    {items.map((item) => (
                        <tr key={item.id} className={`transfer transfer--${item.direction.toLowerCase()}`}>
                            <td>{formatDate(item.createdAt)}</td>
                            <td>{item.direction}</td>
                            <td>{item.fromAccountId.slice(0, 8)}…</td>
                            <td>{item.toAccountId.slice(0, 8)}…</td>
                            <td>
                                {formatMoney(item.amount, item.currency)}
                            </td>
                            <td>{item.status}</td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            )}

            <button onClick={() => setPage((p) => p - 1)} disabled={page === 0}>
                Poprzednia
            </button>
            <span> Strona {page + 1} z {totalPages} </span>
            <button onClick={() => setPage((p) => p + 1)} disabled={page >= totalPages - 1}>
                Następna
            </button>
        </div>
    );

}
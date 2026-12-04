// Keep the HTML forms and the JSON API on the same validation and authorization path.
document.addEventListener("submit", async (event) => {
    const form = event.target;
    if (!form.matches("form[data-api]")) return;
    event.preventDefault();

    const submitter = event.submitter;
    const method = submitter?.dataset.method || form.dataset.method || "POST";
    const url = submitter?.getAttribute("formaction") || form.action;
    const error = document.querySelector("#form-error");
    error.hidden = true;

    const body = {};
    for (const [name, value] of new FormData(form)) {
        if (name.startsWith("_")) continue;
        const type = form.elements.namedItem(name).dataset.type;
        if (type === "number") {
            body[name] = value === "" ? null : Number(value);
        } else if (type === "boolean") {
            body[name] = value === "true";
        } else {
            body[name] = type === "nullable" && value === "" ? null : value;
        }
    }

    if (submitter?.hasAttribute("data-requires-remark") && !body.remark?.trim()) {
        error.textContent = "Enter a remark before rejecting this request.";
        error.hidden = false;
        form.elements.namedItem("remark").focus();
        return;
    }

    const buttons = form.querySelectorAll('button[type="submit"]');
    buttons.forEach((button) => { button.disabled = true; });
    try {
        const headers = { Accept: "application/json" };
        headers[document.querySelector('meta[name="csrf-header"]').content] =
            document.querySelector('meta[name="csrf-token"]').content;
        if (method !== "DELETE") headers["Content-Type"] = "application/json";
        const response = await fetch(url, {
            method,
            headers,
            body: method === "DELETE" ? undefined : JSON.stringify(body)
        });
        if (!response.ok) {
            const details = await response.json().catch(() => ({}));
            throw new Error(details.message || "The form could not be submitted.");
        }
        if (form.dataset.next) location.assign(form.dataset.next);
        else location.reload();
    } catch (failure) {
        error.textContent = failure.message;
        error.hidden = false;
        error.focus();
        buttons.forEach((button) => { button.disabled = false; });
    }
});

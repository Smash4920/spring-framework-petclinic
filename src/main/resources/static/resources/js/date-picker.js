document.querySelectorAll("#birthDate, #date").forEach((field) => {
    const dateFormat = "Y-m-d";

    function parseDate(value) {
        const normalized = value.replaceAll("/", "-");
        if (/^\d{4}-\d{2}-\d{2}$/.test(normalized)) {
            const parsed = flatpickr.parseDate(normalized, dateFormat);
            if (parsed && flatpickr.formatDate(parsed, dateFormat) === normalized) {
                return parsed;
            }
        }
        return undefined;
    }

    const submittedValue = field.value;
    field.value = "";
    const picker = flatpickr(field, {
        dateFormat,
        defaultDate: parseDate(submittedValue),
        disableMobile: true
    });

    // Keep Flatpickr from parsing or clearing typed text on blur, Tab or
    // outside click. Spring validates the submitted text; the picker only
    // synchronizes its calendar with it or supplies a selected date.
    field.removeAttribute("readonly");
    field.value = submittedValue;
    field.addEventListener("change", () => {
        const input = field.value;
        const date = parseDate(input);
        if (date) {
            picker.setDate(date, false);
        } else {
            picker.clear(false);
        }
        field.value = input;
    });
});

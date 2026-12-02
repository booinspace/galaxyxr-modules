export function parseFeatureCommand(command) {
    const match = /^features ([01]) ([01]) ([01]) ([01])(?: ([01])(?: (\d{1,3}) (\d{1,3}) (\d{1,3}) (\d{1,3}) (\d{1,3}) ([01]))?)?$/.exec(command);
    if (match === null) return null;
    const flags = match.slice(1, 6).map(value => value === '1');
    if (match[6] === undefined) return flags;
    const tuning = match.slice(6, 11).map(Number);
    const ranges = [[0, 100], [10, 80], [0, 100], [0, 64], [10, 100]];
    return tuning.every((value, i) => value >= ranges[i][0] && value <= ranges[i][1])
        ? flags.concat(tuning, match[11] === '1') : null;
}

export function applyFeatureSettings(values, {Features, rotation, grab, borderless, tasks}) {
    Features.curvature.value = values[0];
    rotation.setEnabled(values[2]);
    grab.setEnabled(values[2] && values[3]);
    if (borderless !== null) borderless.setEnabled(values[1]);
    for (const entry of tasks.values()) {
        if (!values[0] && entry.session.getValue() > 0) entry.session.set(0);
        // An open menu must not keep callbacks for a feature just switched off.
        for (const attachment of entry.attachments) attachment.ticket.close();
    }
}

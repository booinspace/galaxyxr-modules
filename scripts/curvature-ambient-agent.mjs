/** Start sampling only after the opt-in setting arrives from the existing supervisor. */
export function installAmbientPassthrough(Java, factory, getRepository, getObserver, log) {
    let controller = null;
    let attempted = false;
    let stopping = false;
    let wanted = false;
    let tuning = [28, 32, 56, 4, 63];
    const unavailable = error => log('AMBIENT_UNAVAILABLE', {error: String(error)});
    return {
        pulse(enabled, values) {
            if (stopping) return;
            wanted = enabled;
            if (values.length === 5) tuning = values;
            if (controller !== null) {
                controller.pulse(wanted, ...tuning);
            } else if (wanted && !attempted && getRepository() !== null && getObserver() !== null) {
                attempted = true;
                let organizer = null;
                let ambiguous = false;
                try {
                    Java.choose('com.android.wm.shell.ShellTaskOrganizer', {
                        onMatch(value) {
                            if (stopping) return 'stop';
                            if (organizer !== null) {
                                ambiguous = true;
                                return 'stop';
                            }
                            organizer = Java.retain(value);
                        },
                        onComplete() {
                            try {
                                if (stopping) return;
                                if (organizer === null || ambiguous) throw new Error('No unique Shell task organizer');
                                controller = Java.retain(factory.use('local.gxr.ambient.AmbientPassthrough')
                                    .$new(getRepository(), getObserver(), organizer));
                                controller.pulse(wanted, ...tuning);
                            } catch (error) { unavailable(error); }
                            finally { if (organizer !== null) organizer.$dispose(); }
                        },
                    });
                } catch (error) {
                    if (organizer !== null) organizer.$dispose();
                    unavailable(error);
                }
            }
        },
        stop() {
            stopping = true;
            if (controller !== null) controller.close();
        },
        isStopped() {
            if (controller === null) return true;
            if (!controller.isStopped()) return false;
            controller.$dispose();
            controller = null;
            return true;
        },
    };
}

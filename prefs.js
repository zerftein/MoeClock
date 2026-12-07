// MoeClock preferences
// SPDX-License-Identifier: GPL-2.0-or-later

import Adw from 'gi://Adw';
import Gtk from 'gi://Gtk';

import {ExtensionPreferences} from 'resource:///org/gnome/Shell/Extensions/js/extensions/prefs.js';

const FORMATS = ['system', '24h', '12h'];
const FORMAT_LABELS = ['System default', '24-hour', '12-hour'];

export default class MoeClockPreferences extends ExtensionPreferences {
    fillPreferencesWindow(window) {
        const settings = this.getSettings();

        const page = new Adw.PreferencesPage({
            title: 'Clock',
            icon_name: 'preferences-desktop-theme-symbolic',
        });

        const appearance = new Adw.PreferencesGroup({
            title: 'Appearance',
            description: 'Size and look of the desktop widget.',
        });
        page.add(appearance);

        const scaleAdjustment = new Gtk.Adjustment({
            lower: 0.5,
            upper: 2.5,
            step_increment: 0.1,
            page_increment: 0.5,
            value: settings.get_double('scale'),
        });
        const scaleRow = new Adw.SpinRow({
            title: 'Scale',
            subtitle: 'Digit size relative to the automatically chosen size',
            adjustment: scaleAdjustment,
            digits: 1,
        });
        scaleRow.connect('notify::value', () => {
            settings.set_double('scale', scaleRow.value);
        });
        appearance.add(scaleRow);

        const backdropRow = new Adw.SwitchRow({
            title: 'Backdrop',
            subtitle: 'Show a translucent panel behind the clock',
            active: settings.get_boolean('show-backdrop'),
        });
        backdropRow.connect('notify::active', () => {
            settings.set_boolean('show-backdrop', backdropRow.active);
        });
        appearance.add(backdropRow);

        const positionGroup = new Adw.PreferencesGroup({
            title: 'Position',
            description: 'Drag the clock anywhere on the desktop with the mouse.',
        });
        page.add(positionGroup);

        const resetRow = new Adw.ActionRow({
            title: 'Reset position',
            subtitle: 'Return the clock to the center of the screen',
        });
        const resetButton = new Gtk.Button({
            label: 'Reset',
            valign: Gtk.Align.CENTER,
        });
        resetButton.connect('clicked', () => {
            settings.set_int('x', -1);
            settings.set_int('y', -1);
        });
        resetRow.add_suffix(resetButton);
        resetRow.activatable_widget = resetButton;
        positionGroup.add(resetRow);

        const behaviour = new Adw.PreferencesGroup({
            title: 'Display',
        });
        page.add(behaviour);

        const secondsRow = new Adw.SwitchRow({
            title: 'Show seconds',
            active: settings.get_boolean('show-seconds'),
        });
        secondsRow.connect('notify::active', () => {
            settings.set_boolean('show-seconds', secondsRow.active);
        });
        behaviour.add(secondsRow);

        const dateRow = new Adw.SwitchRow({
            title: 'Show date',
            active: settings.get_boolean('show-date'),
        });
        dateRow.connect('notify::active', () => {
            settings.set_boolean('show-date', dateRow.active);
        });
        behaviour.add(dateRow);

        const blinkRow = new Adw.SwitchRow({
            title: 'Blink colon',
            active: settings.get_boolean('blink-colon'),
        });
        blinkRow.connect('notify::active', () => {
            settings.set_boolean('blink-colon', blinkRow.active);
        });
        behaviour.add(blinkRow);

        const formatRow = new Adw.ComboRow({
            title: 'Time format',
            model: Gtk.StringList.new(FORMAT_LABELS),
        });
        formatRow.selected = Math.max(
            0, FORMATS.indexOf(settings.get_string('clock-format')));
        formatRow.connect('notify::selected', () => {
            settings.set_string('clock-format', FORMATS[formatRow.selected]);
        });
        behaviour.add(formatRow);

        window.add(page);
        window.set_default_size(520, 620);
    }
}

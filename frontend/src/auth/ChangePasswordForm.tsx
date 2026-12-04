import { Alert, Button, PasswordInput, Stack } from '@mantine/core';
import { useState, type FormEvent } from 'react';
import { ApiError, changePassword } from '../api';

const MIN_LENGTH = 12;

export function ChangePasswordForm({ onChanged }: { onChanged: () => void }) {
  const [current, setCurrent] = useState('');
  const [next, setNext] = useState('');
  const [repeat, setRepeat] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [done, setDone] = useState(false);
  const [busy, setBusy] = useState(false);

  async function submit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setDone(false);
    if ([...next].length < MIN_LENGTH) {
      setError(`رمز جدید باید حداقل ${MIN_LENGTH} کاراکتر باشد.`);
      return;
    }
    if (next !== repeat) {
      setError('تکرار رمز جدید یکسان نیست.');
      return;
    }
    setBusy(true);
    try {
      await changePassword(current, next);
      setCurrent('');
      setNext('');
      setRepeat('');
      setDone(true);
      onChanged();
    } catch (err) {
      setError(err instanceof ApiError ? err.message : 'تغییر رمز انجام نشد.');
    } finally {
      setBusy(false);
    }
  }

  return (
    <form onSubmit={submit}>
      <Stack>
        <PasswordInput label="رمز فعلی" dir="ltr" autoComplete="current-password" required
          value={current} onChange={(e) => setCurrent(e.currentTarget.value)} />
        <PasswordInput label="رمز جدید" description={`حداقل ${MIN_LENGTH} کاراکتر`} dir="ltr"
          autoComplete="new-password" required value={next} onChange={(e) => setNext(e.currentTarget.value)} />
        <PasswordInput label="تکرار رمز جدید" dir="ltr" autoComplete="new-password" required
          value={repeat} onChange={(e) => setRepeat(e.currentTarget.value)} />
        {error && <Alert color="red">{error}</Alert>}
        {done && <Alert color="green">رمز عبور تغییر کرد.</Alert>}
        <Button type="submit" loading={busy}>تغییر رمز</Button>
      </Stack>
    </form>
  );
}

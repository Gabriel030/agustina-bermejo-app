import { toast } from '@/components/ui/toast-store';
import { apiFetchBlob } from '@/api/client';

export async function openReceiptFile(receiptId) {
  const preview = window.open('', '_blank');
  try {
    const { blob } = await apiFetchBlob(`/bank-transfer-receipts/${receiptId}/file`);
    const url = URL.createObjectURL(blob);
    if (preview) {
      preview.location.href = url;
    } else {
      window.location.assign(url);
    }
  } catch {
    preview?.close();
    toast.error('No pudimos abrir el comprobante. Probá de nuevo.');
  }
}


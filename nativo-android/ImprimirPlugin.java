package cr.silex.movil;

import android.content.Context;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.util.Base64;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.FileOutputStream;
import java.io.IOException;

/** Imprime el PDF de la factura con el servicio de impresión de Android (impresoras por wifi, Mopria, etc.). */
@CapacitorPlugin(name = "Imprimir")
public class ImprimirPlugin extends Plugin {

    @PluginMethod
    public void pdf(PluginCall call) {
        String datos = call.getString("datos");
        String nombre = call.getString("nombre", "Factura.pdf");
        if (datos == null || datos.isEmpty()) {
            call.reject("Falta el PDF.");
            return;
        }

        final byte[] bytes = Base64.decode(datos, Base64.DEFAULT);
        getActivity().runOnUiThread(() -> {
            PrintManager impresion = (PrintManager) getActivity().getSystemService(Context.PRINT_SERVICE);
            impresion.print(nombre, new PrintDocumentAdapter() {
                @Override
                public void onLayout(PrintAttributes anterior, PrintAttributes nuevo, CancellationSignal cancelar,
                                     LayoutResultCallback respuesta, Bundle extras) {
                    if (cancelar.isCanceled()) {
                        respuesta.onLayoutCancelled();
                        return;
                    }
                    respuesta.onLayoutFinished(new PrintDocumentInfo.Builder(nombre)
                            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                            .build(), true);
                }

                @Override
                public void onWrite(PageRange[] paginas, ParcelFileDescriptor destino, CancellationSignal cancelar,
                                    WriteResultCallback respuesta) {
                    try (FileOutputStream salida = new FileOutputStream(destino.getFileDescriptor())) {
                        salida.write(bytes);
                        respuesta.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
                    } catch (IOException error) {
                        respuesta.onWriteFailed(error.getMessage());
                    }
                }
            }, null);
            call.resolve();
        });
    }
}

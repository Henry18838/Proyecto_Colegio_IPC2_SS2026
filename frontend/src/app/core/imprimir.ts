/**
 * Abre un documento (comprobante o solvencia) en una ventana nueva lista para imprimir.
 * Desde el cuadro de impresión se puede elegir "Guardar como PDF".
 * Recibe el HTML ya armado por Angular, que escapa los datos antes de dibujarlos.
 */
export function imprimirDocumento(titulo: string, cuerpoHtml: string): void {
  const ventana = window.open('', '_blank', 'width=820,height=900');
  if (!ventana) {
    return;
  }
  const estilos = `
    body { font-family: Arial, Helvetica, sans-serif; color: #111; margin: 32px; }
    h1 { font-size: 20px; margin: 0 0 4px; }
    h2 { font-size: 16px; margin: 16px 0 8px; }
    .encabezado { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 2px solid #111; padding-bottom: 12px; margin-bottom: 16px; }
    .numero { font-size: 18px; font-weight: bold; }
    .muted { color: #555; font-size: 13px; }
    dl { display: grid; grid-template-columns: 180px 1fr; gap: 6px 12px; margin: 0; }
    dt { color: #555; }
    dd { margin: 0; }
    .total { margin-top: 16px; font-size: 18px; font-weight: bold; text-align: right; }
    .sello { margin-top: 48px; display: flex; justify-content: space-between; font-size: 13px; }
    .sello div { border-top: 1px solid #111; padding-top: 6px; width: 240px; text-align: center; }
    .botones { display: none; }
  `;
  ventana.document.write(
    `<!doctype html><html lang="es"><head><meta charset="utf-8"><title>${titulo}</title>` +
      `<style>${estilos}</style></head><body>${cuerpoHtml}</body></html>`,
  );
  ventana.document.close();
  ventana.focus();
  ventana.print();
}

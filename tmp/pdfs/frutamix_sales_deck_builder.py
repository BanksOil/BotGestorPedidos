from pathlib import Path
from textwrap import wrap

from reportlab.lib.colors import Color, HexColor, white, black
from reportlab.lib.pagesizes import landscape
from reportlab.lib.units import inch
from reportlab.lib.utils import ImageReader
from reportlab.pdfgen import canvas


ROOT = Path(__file__).resolve().parents[2]
OUTPUT_DIR = ROOT / "output" / "pdf"
PDF_PATH = OUTPUT_DIR / "presentacion_servicio_frutamix.pdf"

APP_LOGIN = Path(r"C:\Users\zarco\AppData\Local\Temp\Screenshot_20260821_181311.jpg")
APP_ORDERS_NEW = Path(r"C:\Users\zarco\AppData\Local\Temp\Screenshot_20260821_181353.jpg")
APP_FLAVORS = Path(r"C:\Users\zarco\AppData\Local\Temp\Screenshot_20260821_181404.jpg")
APP_ASSIGN = Path(r"C:\Users\zarco\AppData\Local\Temp\Screenshot_20260821_181413.jpg")
APP_ORDERS_DELIVERED = Path(r"C:\Users\zarco\AppData\Local\Temp\Screenshot_20260821_181422.jpg")
APP_ROUTE = Path(r"C:\Users\zarco\AppData\Local\Temp\Screenshot_20260821_181432.jpg")
APP_MENU = Path(r"C:\Users\zarco\AppData\Local\Temp\Screenshot_20260821_181440.jpg")
APP_PRICING = Path(r"C:\Users\zarco\AppData\Local\Temp\Screenshot_20260821_181446.jpg")
APP_SALES = Path(r"C:\Users\zarco\AppData\Local\Temp\Screenshot_20260821_181454.jpg")
BOT_ICON = ROOT / "backend" / "src" / "main" / "resources" / "bot" / "frutamixbot.png"

PAGE_W, PAGE_H = landscape((11 * inch, 8.5 * inch))
MARGIN = 28

NAVY = HexColor("#154A6E")
SKY = HexColor("#DCEBFA")
LILAC = HexColor("#EBDCF9")
MINT = HexColor("#DFF1EB")
SAND = HexColor("#F6E9D3")
ROSE = HexColor("#F9E3EA")
TEXT = HexColor("#223042")
MUTED = HexColor("#536274")
BLUE = HexColor("#2A6FD6")
GREEN = HexColor("#1E9B5C")
GOLD = HexColor("#C68510")
LINE = HexColor("#C9D8E8")


def rounded_card(pdf, x, y, w, h, fill, radius=24, stroke=None, shadow=True):
    if shadow:
        pdf.setFillColor(Color(0, 0, 0, alpha=0.08))
        pdf.roundRect(x + 4, y - 5, w, h, radius, stroke=0, fill=1)
    pdf.setFillColor(fill)
    if stroke:
        pdf.setStrokeColor(stroke)
        pdf.setLineWidth(1)
        pdf.roundRect(x, y, w, h, radius, stroke=1, fill=1)
    else:
        pdf.roundRect(x, y, w, h, radius, stroke=0, fill=1)


def draw_wrapped(pdf, text, x, y, width, font="Helvetica", size=13, color=TEXT, leading=18):
    pdf.setFillColor(color)
    pdf.setFont(font, size)
    max_chars = max(18, int(width / (size * 0.48)))
    current_y = y
    for paragraph in text.split("\n"):
        for line in wrap(paragraph, max_chars):
            pdf.drawString(x, current_y, line)
            current_y -= leading
        current_y -= 4
    return current_y


def draw_title(pdf, eyebrow, title, subtitle=None):
    pdf.setFillColor(NAVY)
    pdf.setFont("Helvetica-Bold", 14)
    pdf.drawString(MARGIN, PAGE_H - 34, eyebrow)
    pdf.setFillColor(TEXT)
    pdf.setFont("Helvetica-Bold", 28)
    pdf.drawString(MARGIN, PAGE_H - 62, title)
    if subtitle:
        draw_wrapped(
            pdf,
            subtitle,
            MARGIN,
            PAGE_H - 88,
            PAGE_W - 2 * MARGIN,
            size=13,
            color=MUTED,
            leading=17,
        )


def draw_badge(pdf, x, y, w, h, label, value, fill, accent):
    rounded_card(pdf, x, y, w, h, fill, radius=18, shadow=False)
    pdf.setFillColor(TEXT)
    pdf.setFont("Helvetica", 11)
    pdf.drawString(x + 14, y + h - 17, label)
    pdf.setFillColor(accent)
    pdf.setFont("Helvetica-Bold", 15)
    max_chars = max(7, int((w - 28) / 9.5))
    lines = wrap(value, max_chars)[:2]
    line_y = y + 17
    if len(lines) == 2:
        line_y = y + 25
    for index, line in enumerate(lines):
        pdf.drawString(x + 14, line_y - (index * 15), line)


def fit_image(path, box_w, box_h):
    reader = ImageReader(str(path))
    img_w, img_h = reader.getSize()
    scale = min(box_w / img_w, box_h / img_h)
    return reader, img_w * scale, img_h * scale


def draw_phone_shot(pdf, path, x, y, w, h, label=None):
    rounded_card(pdf, x, y, w, h, white, radius=28)
    inner_x = x + 12
    inner_y = y + 12
    inner_w = w - 24
    inner_h = h - 24
    reader, draw_w, draw_h = fit_image(path, inner_w, inner_h)
    pdf.drawImage(reader, inner_x + (inner_w - draw_w) / 2, inner_y + (inner_h - draw_h) / 2, draw_w, draw_h, preserveAspectRatio=True, mask="auto")
    if label:
        rounded_card(pdf, x + 14, y + h - 42, 130, 26, white, radius=12, shadow=False)
        pdf.setFillColor(NAVY)
        pdf.setFont("Helvetica-Bold", 11)
        pdf.drawString(x + 26, y + h - 25, label)


def bullet_list(pdf, items, x, y, width, accent=BLUE):
    current_y = y
    for item in items:
        pdf.setFillColor(accent)
        pdf.circle(x + 5, current_y + 3, 3, fill=1, stroke=0)
        current_y = draw_wrapped(pdf, item, x + 16, current_y + 7, width - 16, size=13, color=TEXT, leading=17)
        current_y -= 2
    return current_y


def cover_page(pdf):
    pdf.setFillColor(SKY)
    pdf.rect(0, 0, PAGE_W, PAGE_H, stroke=0, fill=1)
    pdf.setFillColor(LILAC)
    pdf.circle(PAGE_W - 70, PAGE_H - 40, 120, fill=1, stroke=0)
    pdf.setFillColor(ROSE)
    pdf.circle(90, 20, 90, fill=1, stroke=0)

    rounded_card(pdf, 30, 52, PAGE_W - 60, PAGE_H - 104, white, radius=30)
    pdf.setFillColor(NAVY)
    title_end_y = draw_wrapped(
        pdf,
        "Bot de pedidos +\nApp de gestion",
        58,
        PAGE_H - 118,
        420,
        font="Helvetica-Bold",
        size=31,
        color=NAVY,
        leading=34,
    )
    pdf.setFillColor(TEXT)
    pdf.setFont("Helvetica-Bold", 18)
    intro_end_y = draw_wrapped(
        pdf,
        "Una solucion adaptable para tomar pedidos, organizar la operacion y tener visibilidad comercial.",
        58,
        title_end_y - 6,
        340,
        font="Helvetica-Bold",
        size=18,
        leading=22,
    )

    draw_wrapped(
        pdf,
        "Pensada para negocios que reciben pedidos por chat y necesitan operar mas rapido, con menos errores y mejor control. Las pantallas mostradas son ilustrativas y la implementacion puede adaptarse a distintos giros.",
        58,
        intro_end_y - 10,
        340,
        size=14,
        leading=19,
    )

    draw_badge(pdf, 58, 110, 132, 70, "Canal", "Chat", SKY, BLUE)
    draw_badge(pdf, 204, 110, 132, 70, "Operacion", "App", MINT, GREEN)
    draw_badge(pdf, 350, 110, 132, 70, "Control", "Datos", SAND, GOLD)

    draw_phone_shot(pdf, APP_LOGIN, 490, 88, 250, 430, "Acceso seguro")
    pdf.showPage()


def page_cliente_y_pedidos(pdf):
    pdf.setFillColor(white)
    pdf.rect(0, 0, PAGE_W, PAGE_H, stroke=0, fill=1)
    draw_title(
        pdf,
        "1. CAPTACION Y REGISTRO",
        "El cliente solicita facil y el negocio recibe orden",
        "La experiencia inicia con un flujo claro para que el negocio vea de inmediato quien pidio, que necesita y si ya cuenta con informacion suficiente para operarlo.",
    )

    rounded_card(pdf, 36, 84, 320, 410, SKY)
    pdf.setFillColor(NAVY)
    pdf.setFont("Helvetica-Bold", 20)
    pdf.drawString(56, 462, "Lo que resuelve")
    bullet_list(
        pdf,
        [
            "Centraliza nuevas solicitudes en una sola vista.",
            "Muestra cliente, volumen, categorias o variantes y datos de entrega.",
            "Reduce mensajes perdidos y acelera la atencion operativa.",
            "Permite detectar rapido si el pedido ya puede avanzar al siguiente paso.",
        ],
        56,
        432,
        250,
    )

    draw_badge(pdf, 56, 118, 110, 60, "Vista", "Pedidos", LILAC, NAVY)
    draw_badge(pdf, 178, 118, 110, 60, "Clave", "Flujo", MINT, GREEN)

    draw_phone_shot(pdf, APP_ORDERS_NEW, 386, 90, 170, 396, "Pedidos")
    draw_phone_shot(pdf, APP_MENU, 572, 90, 170, 396, "Menu")
    pdf.showPage()


def page_operacion(pdf):
    pdf.setFillColor(white)
    pdf.rect(0, 0, PAGE_W, PAGE_H, stroke=0, fill=1)
    draw_title(
        pdf,
        "2. OPERACION Y ENTREGA",
        "Asigna tareas y planea recorridos sin improvisar",
        "El sistema ayuda a repartir trabajo entre responsables y a preparar entregas o visitas con una ruta sugerida para ahorrar tiempo.",
    )

    draw_phone_shot(pdf, APP_ASSIGN, 36, 96, 250, 388, "Asignacion")
    draw_phone_shot(pdf, APP_ROUTE, 300, 96, 250, 388, "Ruta sugerida")

    rounded_card(pdf, 566, 96, 178, 388, LILAC)
    pdf.setFillColor(NAVY)
    pdf.setFont("Helvetica-Bold", 20)
    pdf.drawString(586, 452, "Beneficios")
    bullet_list(
        pdf,
        [
            "Asignacion por categoria, zona, producto o responsable.",
            "Cambio rapido de responsable sin rehacer el pedido.",
            "Vista operativa con distancia, tiempo y volumen por atender.",
            "Mejor coordinacion entre produccion, atencion y reparto.",
        ],
        586,
        424,
        138,
        accent=GREEN,
    )
    pdf.showPage()


def page_precios_y_catalogo(pdf):
    pdf.setFillColor(white)
    pdf.rect(0, 0, PAGE_W, PAGE_H, stroke=0, fill=1)
    draw_title(
        pdf,
        "3. CONTROL COMERCIAL",
        "Maneja catalogo y precios desde la app",
        "El operador puede administrar productos o servicios activos y definir reglas comerciales generales o preferenciales segun el tipo de cliente.",
    )

    rounded_card(pdf, 36, 92, 244, 392, white, stroke=LINE)
    pdf.setFillColor(NAVY)
    pdf.setFont("Helvetica-Bold", 20)
    pdf.drawString(58, 452, "Valor para el negocio")
    bullet_list(
        pdf,
        [
            "Catalogo visible y ordenado para la operacion diaria.",
            "Activacion o desactivacion de productos o servicios segun disponibilidad.",
            "Precio base y precio preferencial sin exponer la logica interna al cliente.",
            "Flexibilidad para manejar promociones, mayoreo o clientes frecuentes.",
        ],
        58,
        424,
        190,
        accent=GOLD,
    )

    draw_phone_shot(pdf, APP_FLAVORS, 300, 92, 210, 392, "Sabores")
    draw_phone_shot(pdf, APP_PRICING, 530, 92, 210, 392, "Precios")
    pdf.showPage()


def page_ventas(pdf):
    pdf.setFillColor(white)
    pdf.rect(0, 0, PAGE_W, PAGE_H, stroke=0, fill=1)
    draw_title(
        pdf,
        "4. SEGUIMIENTO Y RESULTADOS",
        "De la operacion al reporte diario",
        "Cada movimiento relevante queda registrado y la app resume pedidos completados, volumen operado y total facturado por dia.",
    )

    draw_phone_shot(pdf, APP_ORDERS_DELIVERED, 36, 92, 220, 392, "Entregados")
    draw_phone_shot(pdf, APP_SALES, 272, 92, 250, 392, "Ventas por dia")

    rounded_card(pdf, 540, 92, 204, 392, SAND)
    pdf.setFillColor(TEXT)
    pdf.setFont("Helvetica-Bold", 20)
    pdf.drawString(560, 452, "Lo que gana el dueno")
    bullet_list(
        pdf,
        [
            "Vision diaria del dinero vendido.",
            "Conteo de volumen, servicios o pedidos completados.",
            "Exportacion de PDF para compartir o archivar reportes.",
            "Base real para medir crecimiento del servicio.",
        ],
        560,
        424,
        160,
        accent=BLUE,
    )
    pdf.showPage()


def page_cierre(pdf):
    pdf.setFillColor(SKY)
    pdf.rect(0, 0, PAGE_W, PAGE_H, stroke=0, fill=1)
    rounded_card(pdf, 34, 50, PAGE_W - 68, PAGE_H - 100, white, radius=34)

    pdf.setFillColor(NAVY)
    pdf.setFont("Helvetica-Bold", 23)
    pdf.drawString(56, PAGE_H - 104, "Una herramienta adaptable a varios giros")

    draw_wrapped(
        pdf,
        "Esta solucion convierte conversaciones en pedidos claros, coordina la operacion diaria y da visibilidad comercial para tomar mejores decisiones.",
        56,
        PAGE_H - 154,
        430,
        size=15,
        leading=20,
    )

    rounded_card(pdf, 56, 158, 308, 190, LILAC)
    pdf.setFillColor(TEXT)
    pdf.setFont("Helvetica-Bold", 20)
    pdf.drawString(78, 316, "Ideal para negocios que quieren")
    bullet_list(
        pdf,
        [
            "Atender solicitudes sin saturar al equipo.",
            "Asignar tareas, entregas o servicios con orden.",
            "Gestionar reglas comerciales desde la app.",
            "Ver resultados del dia sin llevar cuentas aparte.",
        ],
        78,
        286,
        250,
        accent=NAVY,
    )

    rounded_card(pdf, 390, 158, 320, 190, NAVY)
    pdf.setFillColor(white)
    pdf.setFont("Helvetica-Bold", 20)
    pdf.drawString(414, 316, "Mensaje comercial sugerido")
    draw_wrapped(
        pdf,
        "Te entregamos una solucion que recibe pedidos desde el bot, organiza a tu equipo desde la app y te muestra informacion real para tomar mejores decisiones en distintos modelos de negocio.",
        414,
        286,
        248,
        font="Helvetica-Bold",
        size=12,
        color=white,
        leading=16,
    )
    pdf.setFont("Helvetica", 11)
    pdf.drawString(414, 182, "Presentacion comercial adaptable y lista para compartir.")

    pdf.setFillColor(MUTED)
    pdf.setFont("Helvetica", 10)
    pdf.drawString(56, 72, "Documento generado el 22 ago 2026 con capturas ilustrativas.")
    pdf.save()


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    pdf = canvas.Canvas(str(PDF_PATH), pagesize=(PAGE_W, PAGE_H))
    pdf.setTitle("Presentacion comercial Fruta Mix Bot + App")
    pdf.setAuthor("Codex")
    cover_page(pdf)
    page_cliente_y_pedidos(pdf)
    page_operacion(pdf)
    page_precios_y_catalogo(pdf)
    page_ventas(pdf)
    page_cierre(pdf)


if __name__ == "__main__":
    main()

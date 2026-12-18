import flet as ft
import requests
from bs4 import BeautifulSoup
def get_exchange_rates():
    try:
        page = requests.get("https://sp-today.com/")
        src = page.content
        soup = BeautifulSoup(src, "lxml")
        
        all_spans = soup.find_all("span", {'class': 'transition-colors'})
        
        if len(all_spans) >= 2:
            sell_price = float(all_spans[0].text.strip())  # سعر البيع
            buy_price = float(all_spans[1].text.strip())   # سعر الشراء
            return sell_price, buy_price
        else:
            price = float(all_spans[0].text.strip())
            return price, price
    except:
        return None, None

def format_result(value):
    """تنسيق الرقم: إذا كان صحيحاً يظهر بدون أصفار، وإلا يظهر بعشريين"""
    if value == int(value):
        return f"{int(value):,}"
    else:
        return f"{value:,.2f}"

def main(page: ft.Page):
    page.title = "Currency Converter"
    page.bgcolor = ft.Colors.BLACK
    page.horizontal_alignment = ft.CrossAxisAlignment.CENTER
    page.vertical_alignment = ft.MainAxisAlignment.CENTER
    page.theme_mode = ft.ThemeMode.DARK

    sell_price, buy_price = get_exchange_rates()

    if sell_price is None:
        page.add(ft.Text("Wi-F تحقق من اتصالك با ", size=30, color=ft.Colors.WHITE))
        return

    title = ft.Text("Currency Converter", size=30, weight=ft.FontWeight.BOLD, color=ft.Colors.GREY)
    
    # عرض الأسعار (مع الرقمين بعد الفاصلة)
    prices_text = ft.Text(
        f"سعر بيع الدولار: {buy_price:.2f} ل.س\n سعر شراء الدولار: {sell_price:.2f} .ل.س",
        size=18, color=ft.Colors.WHITE, text_align=ft.TextAlign.CENTER
    )

    amount_field = ft.TextField(label="أدخل المبلغ", width=300, border_color=ft.Colors.BLACK, text_align=ft.TextAlign.CENTER, color=ft.Colors.WHITE)
    result_text = ft.Text("", size=24, color=ft.Colors.AMBER_200)

    def convert_to_syp(e):
        try:
            amount = float(amount_field.value)
            result = amount * (sell_price * 100)
            formatted_result = format_result(result)
            result_text.value = f"  {formatted_result} ليرة"
            page.update()
        except:
            result_text.value = " أدخل رقماً صحيحاً"
            page.update()

    def convert_to_usd(e):
        try:
            amount = float(amount_field.value)
            result = amount / (buy_price * 100)
            formatted_result = format_result(result)
            result_text.value = f" {formatted_result} دولار"
            page.update()
        except:
            result_text.value = " أدخل رقماً صحيحاً"
            page.update()

    btn_row = ft.Row([
        ft.ElevatedButton("ليرة → دولار", on_click=convert_to_syp, bgcolor=ft.Colors.WHITE, color=ft.Colors.GREEN, width=150),
        ft.ElevatedButton("دولار → ليرة", on_click=convert_to_usd, bgcolor=ft.Colors.WHITE, color=ft.Colors.RED, width=150),
    ], alignment=ft.MainAxisAlignment.CENTER, spacing=20)

    page.add(
        ft.Container(
            content=ft.Column(
                [title, ft.Divider(height=20, color=ft.Colors.BLACK), prices_text,
                 ft.Divider(height=50, color=ft.Colors.BLACK), amount_field,
                 ft.Divider(height=30, color=ft.Colors.BLACK), btn_row,
                 ft.Divider(height=30, color=ft.Colors.BLACK), result_text],
                horizontal_alignment=ft.CrossAxisAlignment.CENTER, spacing=10
            ),
            padding=70, bgcolor=ft.Colors.BLACK, border_radius=500, width=500,
        )
    )

ft.app(target=main)
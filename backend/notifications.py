import smtplib
from email.mime.text import MIMEText
from email.mime.multipart import MIMEMultipart
import os
from typing import Dict, Any

SMTP_SERVER = "smtp.gmail.com"
SMTP_PORT = 587

def send_email_report(to_email: str, raw_results: Dict[str, Any]) -> bool:
    smtp_email = os.getenv("SMTP_EMAIL")
    smtp_password = os.getenv("SMTP_PASSWORD")

    if not smtp_email or not smtp_password:
        print("⚠️ [Notifications] SMTP credentials missing in .env! Simulating email send...")
        print(f"📧 Would have sent to {to_email} with {len(raw_results.get('amazon', [])) + len(raw_results.get('ebay', []))} items.")
        return True

    # Build the HTML content
    html_content = """
    <html>
      <body style="font-family: Arial, sans-serif; background-color: #f4f4f5; padding: 20px;">
        <div style="max-width: 600px; margin: 0 auto; background-color: #ffffff; padding: 30px; border-radius: 12px; box-shadow: 0 4px 6px rgba(0,0,0,0.05);">
          <h1 style="color: #4c1d95; text-align: center; margin-bottom: 30px;">Your CartlogAI Shopping List</h1>
    """

    def generate_store_section(store_name, items):
        if not items: return ""
        section = f"<h2 style='color: #1f2937; border-bottom: 2px solid #e5e7eb; padding-bottom: 8px;'>{store_name}</h2>"
        for item in items:
            title = item.get('title', 'Unknown Product')
            price = item.get('price', 'Price not listed')
            url = item.get('url', '#')
            image_url = item.get('image_url')
            
            section += f"""
            <div style="display: flex; align-items: start; margin-bottom: 20px; padding: 15px; border: 1px solid #e5e7eb; border-radius: 8px;">
              {f'<img src="{image_url}" style="width: 80px; height: 80px; object-fit: cover; border-radius: 6px; margin-right: 15px;" />' if image_url else ''}
              <div>
                <h3 style="margin: 0 0 5px 0; font-size: 16px;"><a href="{url}" style="color: #2563eb; text-decoration: none;">{title}</a></h3>
                <p style="margin: 0; font-weight: bold; color: #059669;">{price}</p>
              </div>
            </div>
            """
        return section

    html_content += generate_store_section("Amazon", raw_results.get("amazon", []))
    html_content += generate_store_section("eBay", raw_results.get("ebay", []))
    html_content += """
        </div>
        <p style="text-align: center; color: #6b7280; font-size: 12px; margin-top: 20px;">Sent via CartlogAI AR Assistant</p>
      </body>
    </html>
    """

    msg = MIMEMultipart("alternative")
    msg['Subject'] = "Your CartlogAI Product Search Results 🚀"
    msg['From'] = smtp_email
    msg['To'] = to_email

    msg.attach(MIMEText(html_content, "html"))

    try:
        server = smtplib.SMTP(SMTP_SERVER, SMTP_PORT)
        server.starttls()
        server.login(smtp_email, smtp_password)
        server.send_message(msg)
        server.quit()
        print(f"✅ [Notifications] Successfully sent email to {to_email}")
        return True
    except Exception as e:
        print(f"❌ [Notifications] Failed to send email: {e}")
        return False

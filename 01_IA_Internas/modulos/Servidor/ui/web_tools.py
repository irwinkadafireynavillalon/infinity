"""Herramientas de búsqueda web y lectura de documentos para el chat Infinity."""
from __future__ import annotations

import base64
import ipaddress
import re
import socket
import zipfile
from html.parser import HTMLParser
from io import BytesIO
from urllib.parse import parse_qs, unquote, urlparse

import httpx

MAX_DOCUMENT_BYTES = 15 * 1024 * 1024
MAX_WEB_BYTES = 4 * 1024 * 1024
MAX_DOWNLOAD_BYTES = 50 * 1024 * 1024


class _SearchParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.results = []
        self.current = None
        self.capture = None
        self.snippet_target = None

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        classes = set((attrs.get("class") or "").split())
        if tag == "a" and "result__a" in classes:
            self.current = {"title": "", "url": attrs.get("href", ""), "snippet": ""}
            self.capture = "title"
        elif "result__snippet" in classes and self.results:
            self.snippet_target = self.results[-1]
            self.capture = "snippet"

    def handle_data(self, data):
        if self.current is not None and self.capture == "title":
            self.current["title"] += data
        elif self.snippet_target is not None and self.capture == "snippet":
            self.snippet_target["snippet"] += data

    def handle_endtag(self, tag):
        if tag == "a" and self.current is not None:
            self.current["title"] = self.current["title"].strip()
            self.results.append(self.current)
            self.current = None
            self.capture = None
        elif tag == "div" and self.snippet_target is not None:
            self.snippet_target["snippet"] = self.snippet_target["snippet"].strip()
            self.snippet_target = None
            self.capture = None


async def search_web(query: str, limit: int = 6) -> list[dict]:
    query = str(query or "").strip()
    if not query or len(query) > 500:
        raise ValueError("La consulta debe tener entre 1 y 500 caracteres.")
    limit = max(1, min(int(limit), 8))
    headers = {"User-Agent": "Mozilla/5.0 (compatible; InfinityAssistant/1.0)"}
    async with httpx.AsyncClient(timeout=18, follow_redirects=True, headers=headers) as client:
        response = await client.get("https://html.duckduckgo.com/html/", params={"q": query})
        response.raise_for_status()
    parser = _SearchParser()
    parser.feed(response.text[:2_000_000])
    results = []
    for item in parser.results:
        url = item.get("url", "")
        if url.startswith("//"):
            url = "https:" + url
        if "duckduckgo.com/l/" in url:
            url = unquote(parse_qs(urlparse(url).query).get("uddg", [""])[0])
        if url.startswith(("http://", "https://")):
            results.append({
                "title": item.get("title", "")[:300],
                "url": url,
                "snippet": item.get("snippet", "")[:700],
            })
        if len(results) >= limit:
            break
    return results


def _validate_public_url(url: str) -> str:
    parsed = urlparse(str(url or ""))
    if parsed.scheme not in ("http", "https") or not parsed.hostname:
        raise ValueError("Solo se permiten direcciones HTTP/HTTPS públicas.")
    host = parsed.hostname
    if host.lower() == "localhost" or host.endswith((".local", ".internal")):
        raise ValueError("No se permiten direcciones locales.")
    try:
        addresses = {
            item[4][0]
            for item in socket.getaddrinfo(
                host,
                parsed.port or (443 if parsed.scheme == "https" else 80),
                type=socket.SOCK_STREAM,
            )
        }
        if not addresses or any(not ipaddress.ip_address(ip).is_global for ip in addresses):
            raise ValueError("La dirección no es pública.")
    except socket.gaierror as exc:
        raise ValueError("No se pudo resolver el dominio.") from exc
    return url


async def fetch_webpage(url: str) -> dict:
    url = _validate_public_url(url)
    headers = {"User-Agent": "Mozilla/5.0 (compatible; InfinityAssistant/1.0)"}
    async with httpx.AsyncClient(timeout=20, follow_redirects=True, headers=headers) as client:
        async with client.stream("GET", url) as response:
            response.raise_for_status()
            final_url = str(response.url)
            _validate_public_url(final_url)
            content_type = response.headers.get("content-type", "").lower()
            if not any(x in content_type for x in ("text/html", "text/plain", "application/pdf")):
                raise ValueError("El tipo de contenido no es HTML, texto o PDF.")
            chunks, total = [], 0
            async for chunk in response.aiter_bytes():
                total += len(chunk)
                if total > MAX_WEB_BYTES:
                    raise ValueError("La página supera el límite de 4 MiB.")
                chunks.append(chunk)
    raw = b"".join(chunks)
    if "application/pdf" in content_type:
        return {"url": final_url, "content_type": content_type, "text": _extract_pdf(raw)[:120000]}
    text = raw.decode("utf-8", errors="replace")
    if "html" in content_type:
        parser = _TextParser()
        parser.feed(text[:MAX_WEB_BYTES])
        text = parser.text()
    return {"url": final_url, "content_type": content_type, "text": text[:120000]}


class _TextParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.parts = []
        self.skip = 0

    def handle_starttag(self, tag, attrs):
        if tag in ("script", "style", "noscript", "svg"):
            self.skip += 1

    def handle_endtag(self, tag):
        if tag in ("script", "style", "noscript", "svg") and self.skip:
            self.skip -= 1
        elif tag in ("p", "div", "br", "li", "h1", "h2", "h3", "tr"):
            self.parts.append("\n")

    def handle_data(self, data):
        if not self.skip:
            clean = re.sub(r"\s+", " ", data).strip()
            if clean:
                self.parts.append(clean)

    def text(self):
        return re.sub(r"\n{3,}", "\n\n", "\n".join(self.parts)).strip()


def _extract_pdf(raw: bytes) -> str:
    try:
        from pypdf import PdfReader
    except ImportError as exc:
        raise ValueError("Para leer PDF instala pypdf: pip install pypdf") from exc
    reader = PdfReader(BytesIO(raw))
    pages = []
    for index, page in enumerate(reader.pages[:150]):
        pages.append(f"[Página {index + 1}]\n{page.extract_text() or ''}")
    return "\n\n".join(pages)


def read_document(filename: str, data_url: str) -> dict:
    name = str(filename or "documento").replace("\\", "/").split("/")[-1][:180]
    encoded = str(data_url or "")
    if "," in encoded and "base64" in encoded[:100].lower():
        encoded = encoded.split(",", 1)[1]
    try:
        raw = base64.b64decode(encoded, validate=True)
    except Exception as exc:
        raise ValueError("El archivo adjunto no es base64 válido.") from exc
    if not raw or len(raw) > MAX_DOCUMENT_BYTES:
        raise ValueError("El archivo está vacío o supera 15 MiB.")
    suffix = name.lower().rsplit(".", 1)[-1] if "." in name else ""
    if suffix == "pdf":
        text = _extract_pdf(raw)
    elif suffix in ("docx", "pptx"):
        with zipfile.ZipFile(BytesIO(raw)) as archive:
            if suffix == "docx":
                paths = ["word/document.xml"]
            else:
                paths = sorted(
                    p for p in archive.namelist()
                    if re.fullmatch(r"ppt/slides/slide\d+\.xml", p)
                )
            parts = []
            from xml.etree import ElementTree as ET
            for item_path in paths:
                if item_path not in archive.namelist():
                    continue
                root = ET.fromstring(archive.read(item_path))
                parts.extend(node.text or "" for node in root.iter() if node.tag.endswith("}t"))
            text = "\n".join(parts)
    elif suffix in ("txt", "md", "csv", "json", "xml", "html", "log", "py", "js", "css", "yaml", "yml"):
        text = raw.decode("utf-8-sig", errors="replace")
        if suffix == "html":
            parser = _TextParser()
            parser.feed(text)
            text = parser.text()
    else:
        raise ValueError("Formato no compatible. Usa PDF, DOCX, PPTX, TXT, MD, CSV, JSON, XML o HTML.")
    text = text.strip()
    if not text:
        raise ValueError("No se encontró texto extraíble. Si el PDF es un escaneo, necesitará OCR.")
    return {
        "filename": name,
        "characters": len(text),
        "text": text[:120000],
        "truncated": len(text) > 120000,
    }


async def download_public_file(url: str) -> dict:
    url = _validate_public_url(url)
    headers = {"User-Agent": "Mozilla/5.0 (compatible; InfinityAssistant/1.0)"}
    async with httpx.AsyncClient(timeout=35, follow_redirects=True, headers=headers) as client:
        async with client.stream("GET", url) as response:
            response.raise_for_status()
            final_url = str(response.url)
            _validate_public_url(final_url)
            content_type = response.headers.get("content-type", "application/octet-stream").split(";", 1)[0]
            disposition = response.headers.get("content-disposition", "")
            match = re.search(r"filename\*=UTF-8''([^;]+)|filename=\"?([^\";]+)", disposition, re.I)
            filename = unquote((match.group(1) or match.group(2)).strip()) if match else unquote(urlparse(final_url).path.rsplit("/", 1)[-1])
            filename = re.sub(r"[^A-Za-z0-9._ -]", "_", filename).strip(" .")[:160] or "download"
            chunks, total = [], 0
            async for chunk in response.aiter_bytes():
                total += len(chunk)
                if total > MAX_DOWNLOAD_BYTES:
                    raise ValueError("La descarga supera el límite de 50 MiB.")
                chunks.append(chunk)
    data = b"".join(chunks)
    if not data:
        raise ValueError("El servidor devolvió un archivo vacío.")
    return {"filename": filename, "content_type": content_type, "data": data, "source_url": final_url}

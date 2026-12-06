"""Auditor local de URL: analiza y normaliza sin resolver ni abrir el destino."""
from __future__ import annotations

import ipaddress
import re
from urllib.parse import parse_qsl, urlencode, urlsplit, urlunsplit

_TRACKING_KEYS = {
    "fbclid", "gclid", "dclid", "gbraid", "wbraid", "msclkid", "mc_cid", "mc_eid",
    "igshid", "twclid", "vero_id", "oly_anon_id", "oly_enc_id", "ref_src", "s_cid",
}
_TRACKING_PREFIXES = ("utm_",)
_MAX_URL_LENGTH = 8192


def audit_url(value: str) -> dict:
    """Devuelve una URL normalizada y señales; nunca realiza solicitudes de red."""
    raw = str(value or "").strip()
    if not raw or len(raw) > _MAX_URL_LENGTH:
        raise ValueError("La URL está vacía o supera 8192 caracteres.")
    if any(ord(char) < 32 or ord(char) == 127 for char in raw):
        raise ValueError("La URL contiene caracteres de control.")
    try:
        parsed = urlsplit(raw)
    except ValueError as exc:
        raise ValueError("La URL no tiene un formato válido.") from exc
    scheme = parsed.scheme.casefold()
    if scheme not in {"http", "https"}:
        raise ValueError("Solo se admiten direcciones HTTP o HTTPS.")
    if not parsed.netloc or not parsed.hostname:
        raise ValueError("La URL debe incluir un host.")
    if parsed.username is not None or parsed.password is not None:
        raise ValueError("La URL contiene credenciales incrustadas; quítalas antes de continuar.")
    try:
        port = parsed.port
    except ValueError as exc:
        raise ValueError("La URL contiene un puerto no válido.") from exc
    host_input = parsed.hostname.rstrip(".")
    if not host_input:
        raise ValueError("El nombre de host no es válido.")
    try:
        address = ipaddress.ip_address(host_input.strip("[]"))
    except ValueError:
        address = None
    if address is not None:
        host_ascii = address.compressed.lower()
    else:
        try:
            host_ascii = host_input.encode("idna").decode("ascii").lower()
        except UnicodeError as exc:
            raise ValueError("El nombre de host internacionalizado no se pudo normalizar.") from exc
        labels = host_ascii.split(".")
        if len(host_ascii) > 253 or any(
            not label or len(label) > 63 or not re.fullmatch(r"[a-z0-9](?:[a-z0-9-]*[a-z0-9])?", label)
            for label in labels
        ):
            raise ValueError("El nombre de host contiene etiquetas DNS no válidas.")
    flags: list[str] = []
    if scheme == "http":
        flags.append("unencrypted_http")
    if host_ascii != host_input.casefold():
        flags.append("internationalized_hostname")
    if any(label.startswith("xn--") for label in host_ascii.split(".")):
        flags.append("punycode_hostname")
    if port is not None and port not in ({80} if scheme == "http" else {443}):
        flags.append("nonstandard_port")
    if address is not None:
        flags.append("ip_literal_host")
        if not address.is_global:
            flags.append("nonpublic_ip_host")
    if "\\" in parsed.netloc:
        flags.append("backslash_in_authority")
    try:
        pairs = parse_qsl(parsed.query, keep_blank_values=True, strict_parsing=False, max_num_fields=500)
    except ValueError as exc:
        raise ValueError("La URL contiene demasiados parámetros (límite 500).") from exc
    kept: list[tuple[str, str]] = []
    removed: list[str] = []
    for key, item_value in pairs:
        normalized_key = key.casefold()
        if normalized_key in _TRACKING_KEYS or any(normalized_key.startswith(prefix) for prefix in _TRACKING_PREFIXES):
            removed.append(key)
        else:
            kept.append((key, item_value))
    if removed:
        flags.append("tracking_parameters_removed")
    netloc = host_ascii
    if ":" in host_ascii and address is not None and address.version == 6:
        netloc = f"[{host_ascii}]"
    if port is not None:
        netloc = f"{netloc}:{port}"
    sanitized = urlunsplit((scheme, netloc, parsed.path or "/", urlencode(kept, doseq=True), parsed.fragment))
    review_required = bool(flags)
    return {
        "status": "review_required" if review_required else "no_obvious_signals",
        "sanitized_url": sanitized,
        "host_ascii": host_ascii,
        "risk_flags": flags,
        "tracking_parameters_removed": removed,
        "safe_to_open": not review_required,
        "mode": "local_analysis_no_network",
        "limitations": "No se consulta reputación ni contenido remoto. La ausencia de señales no demuestra que el sitio sea seguro.",
    }

"""Herramientas de búsqueda web y lectura de documentos para el chat Infinity."""
from __future__ import annotations

import base64
import ipaddress
import json
import re
import socket
import zipfile
from html.parser import HTMLParser
from io import BytesIO
from urllib.parse import parse_qs, unquote, urlparse
import httpx

MAX_DOCUMENT_BYTES = 15 * 1024 * 1024
MAX_WEB_BYTES = 4 * 1024 * 1024


class _SearchParser(HTMLParser):
    def __init__(self):
        super().__init__()
        self.results = []
        self._current = None
        self._capture = None
        self._snippet_target = None

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        classes = set((attrs.get("class") or "").split())
        if tag == "a" and "result__a" in classes:
            self._current = {"title": "", "url": attrs.get("href", "")}
            self._capture = "title"
        elif "result__snippet" in classes and self.results:
            self._snippet_target = self.results[-1]
            self._capture = "snippet"

    def handle_data(self, data):
        if self._current is not None and self._capture == "title":
            self._current["title"] += data
        elif self._snippet_target is not None and self._capture == "snippet":
            self._snippet_target["snippet"] = self._snippet_target.get("snippet", "") + data

    def handle_endtag(self, tag):
        if tag == "a" and self._current is not None:
            self._current["title"] = self._current["title"].strip()
            self.results.append(self._current)
            self._current = None
            self._capture = None
        elif tag == "div" and self._snippet_target is not None:
            self._snippet_target["snippet"] = self._snippet_target.get("snippet", "").strip()
            self._snippet_target = None
            self._capture = None

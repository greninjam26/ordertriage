import argparse
from pathlib import Path

import psycopg

from app.gateway import get_gateway
from app.settings import get_settings
from app.sops import archive_missing_sops, save_sop, split_sop
from app.tracing import create_tracer


def import_folder(folder: Path, tenant_id: int | None) -> int:
    sops = [split_sop(file.read_text()) for file in sorted(folder.glob("*.md"))]
    # Stops a wrong folder name from archiving every SOP.
    if not sops:
        raise SystemExit(f"No SOPs found in {folder}")

    gateway = get_gateway()
    embeddings = [
        # The format Gemini recommends for text that will be searched.
        gateway.embed([f"title: {sop.title} | text: {text}" for text in sop.sections])
        for sop in sops
    ]

    settings = get_settings()
    # Saves everything when the block ends, or nothing if there is an error.
    with psycopg.connect(
        host=settings.db_host,
        port=settings.db_port,
        dbname=settings.db_name,
        user="ordertriage_ai",
        password=settings.ai_db_password.get_secret_value(),
    ) as connection:
        for sop, sop_embeddings in zip(sops, embeddings, strict=True):
            save_sop(connection, tenant_id, sop, sop_embeddings)
        archive_missing_sops(connection, tenant_id, [sop.title for sop in sops])
    return len(sops)


def main() -> None:
    parser = argparse.ArgumentParser(description="Import a folder of SOPs")
    parser.add_argument("folder", type=Path)
    # You must pick one, so a store's SOPs are never shared by accident.
    owner = parser.add_mutually_exclusive_group(required=True)
    owner.add_argument("--tenant-id", type=int)
    owner.add_argument("--shared", action="store_true")
    options = parser.parse_args()

    tracer = create_tracer(get_settings())
    try:
        count = import_folder(options.folder, options.tenant_id)
    finally:
        tracer.shutdown()
    print(f"Imported {count} SOPs")


if __name__ == "__main__":
    main()

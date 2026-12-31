import logging
from functools import lru_cache

from langfuse.openai import OpenAI
from openai import OpenAIError
from pydantic import BaseModel, ValidationError

from app.settings import Settings, get_settings

# Must match the size of the embedding column in the database.
EMBEDDING_SIZE = 768
logger = logging.getLogger(__name__)


class ModelError(Exception):
    """The model didn't give a usable answer."""


class ModelGateway:
    def __init__(
        self,
        settings: Settings,
    ):
        self.model = settings.llm_model
        self.client = OpenAI(
            api_key=settings.llm_api_key.get_secret_value(),
            base_url=settings.llm_base_url,
            timeout=settings.llm_timeout_seconds,
            # Retries only problems that may go away, such as a busy server.
            max_retries=2,
        )
        self.embedding_model = settings.embedding_model

    def ask[T: BaseModel](
        self, instructions: str, question: str, answer_type: type[T]
    ) -> T:
        try:
            response = self.client.chat.completions.parse(
                model=self.model,
                messages=[
                    {"role": "system", "content": instructions},
                    {"role": "user", "content": question},
                ],
                response_format=answer_type,
            )
        except (OpenAIError, ValidationError) as error:
            # Only the type, because the full error can contain the user's question.
            logger.warning("Model call failed: %s", type(error).__name__)
            raise ModelError from error

        answer = response.choices[0].message.parsed
        # Empty when the model refuses to answer.
        if answer is None:
            raise ModelError
        return answer

    def embed(self, texts: list[str]) -> list[list[float]]:
        try:
            response = self.client.embeddings.create(
                model=self.embedding_model, input=texts, dimensions=EMBEDDING_SIZE
            )
        except OpenAIError as error:
            logger.warning("Embedding call failed: %s", type(error).__name__)
            raise ModelError from error

        return [item.embedding for item in response.data]


# Reuses one client, so each question doesn't need a new connection.
@lru_cache
def get_gateway() -> ModelGateway:
    return ModelGateway(get_settings())

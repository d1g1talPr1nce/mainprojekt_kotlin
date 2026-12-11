package cz.utb.qrguard.network

import java.io.IOException
import java.net.NoRouteToHostException
import java.net.UnknownHostException

// „Zařízení není připojené“ poznáme podle TYPU výjimky, ne podle textu hlášky –
// text se liší podle verze Androidu i jazyka systému.
// ConnectException sem záměrně nepatří: nastane i s funkčním internetem
// (server odmítne spojení, firewall, proxy), takže by uživatele mátla.
internal fun IOException.isNoConnection(): Boolean =
    this is UnknownHostException || this is NoRouteToHostException

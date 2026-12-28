// Package ids makes UUIDv7 IDs (docs/DATA_MODEL.md).
package ids

import (
	"crypto/rand"
	"encoding/binary"
	"fmt"
	"time"
)

// ID is a UUID.
type ID [16]byte

// New returns a UUIDv7: 48 bits of Unix milliseconds, then random bits.
func New() ID {
	var id ID
	_, _ = rand.Read(id[:])
	ms := uint64(time.Now().UnixMilli())
	binary.BigEndian.PutUint16(id[0:2], uint16(ms>>32))
	binary.BigEndian.PutUint32(id[2:6], uint32(ms))
	id[6] = id[6]&0x0f | 0x70 // version 7
	id[8] = id[8]&0x3f | 0x80 // RFC 9562 variant
	return id
}

func (id ID) String() string {
	return fmt.Sprintf("%x-%x-%x-%x-%x", id[0:4], id[4:6], id[6:8], id[8:10], id[10:16])
}
